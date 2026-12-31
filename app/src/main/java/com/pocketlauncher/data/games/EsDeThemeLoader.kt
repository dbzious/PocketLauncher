package com.pocketlauncher.data.games

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.pocketlauncher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

data class ThemeBackgroundVariant(
    val id: String,
    val displayName: String,
    val imageUri: String
)

data class ThemeImportProgress(
    val themeName: String,
    val extractedFiles: Int,
    val fraction: Float? = null
)

data class EsDeThemeAssets(
    val themeName: String? = null,
    val systemLogos: Map<String, String> = emptyMap(),
    val systemBackgrounds: Map<String, String> = emptyMap(),
    val defaultBackgroundUri: String? = null,
    val backgroundVariants: List<ThemeBackgroundVariant> = emptyList(),
    val isImportedLocal: Boolean = false
) {
    fun resolveBackgroundUri(selectedVariantId: String?, systemId: String? = null): String? {
        if (!selectedVariantId.isNullOrBlank()) {
            backgroundVariants.firstOrNull { it.id.equals(selectedVariantId, ignoreCase = true) }
                ?.let { return it.imageUri }
        }
        if (systemId != null) {
            systemBackgrounds[systemId]?.let { return it }
        }
        return backgroundVariants.firstOrNull()?.imageUri ?: defaultBackgroundUri
    }
}

object EsDeThemeLoader {
    const val BUILTIN_THEME_MONOCHROME = "builtin:monochrome"
    const val BUILTIN_THEME_COLOR = "builtin:color"
    private const val LEGACY_BUILTIN_THEME_SIMPLE = "builtin:simple"

    fun isBuiltInTheme(themeName: String?): Boolean =
        themeName.isNullOrBlank() ||
            themeName.equals(BUILTIN_THEME_MONOCHROME, ignoreCase = true) ||
            themeName.equals(BUILTIN_THEME_COLOR, ignoreCase = true) ||
            themeName.equals(LEGACY_BUILTIN_THEME_SIMPLE, ignoreCase = true)

    fun displayNameForTheme(context: Context, themeName: String?): String = when {
        themeName.isNullOrBlank() -> context.getString(R.string.pocket_hub_theme_builtin_fredoka)
        themeName.equals(BUILTIN_THEME_MONOCHROME, ignoreCase = true) ->
            context.getString(R.string.pocket_hub_theme_builtin_monochrome)
        themeName.equals(BUILTIN_THEME_COLOR, ignoreCase = true) ||
            themeName.equals(LEGACY_BUILTIN_THEME_SIMPLE, ignoreCase = true) ->
            context.getString(R.string.pocket_hub_theme_builtin_color)
        else -> themeName
    }

    private fun loadBuiltInAssetLogos(context: Context, assetDir: String): EsDeThemeAssets {
        val files = runCatching { context.assets.list(assetDir)?.toList() }.getOrNull().orEmpty()
        val logos = LinkedHashMap<String, String>()
        for (file in files) {
            val ext = GameLibraryUtils.fileExtension(file)
            if (ext !in LOGO_EXTENSIONS) continue
            val stem = file.substringBeforeLast('.')
            val lowerStem = stem.lowercase(Locale.ROOT)
            val key = when (lowerStem) {
                "all", "favorites", "recents" -> lowerStem
                else -> GameSystem.fromId(lowerStem)?.id
                    ?: GameSystem.entries.firstOrNull { it.esDeFolderName.equals(stem, ignoreCase = true) }?.id
                    ?: continue
            }
            logos[key] = "asset://$assetDir/$file"
        }
        return EsDeThemeAssets(
            themeName = assetDir,
            systemLogos = logos
        )
    }

    private val LOGO_EXTENSIONS = setOf("svg", "png", "webp", "jpg", "jpeg")
    private val BG_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    private val IMPORT_ALLOWED_EXTENSIONS = setOf("svg", "png", "jpg", "jpeg", "webp", "xml")

    private val _availableThemes = MutableStateFlow<List<String>>(emptyList())
    val availableThemes: StateFlow<List<String>> = _availableThemes.asStateFlow()

    private val _importedThemes = MutableStateFlow<Set<String>>(emptySet())
    val importedThemes: StateFlow<Set<String>> = _importedThemes.asStateFlow()

    private val _activeAssets = MutableStateFlow(EsDeThemeAssets())
    val activeAssets: StateFlow<EsDeThemeAssets> = _activeAssets.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importProgress = MutableStateFlow<ThemeImportProgress?>(null)
    val importProgress: StateFlow<ThemeImportProgress?> = _importProgress.asStateFlow()

    fun clearAllThemes(context: Context) {
        runCatching { File(GameHubStorage.defaultRootDir(context), "themes").deleteRecursively() }
        _availableThemes.value = emptyList()
        _importedThemes.value = emptySet()
        _activeAssets.value = EsDeThemeAssets()
        _isImporting.value = false
        _importProgress.value = null
    }

    @Volatile
    private var lastLoadedKey: String? = null

    private val importMutex = kotlinx.coroutines.sync.Mutex()
    private val THEME_NAME_BAD_CHARS = Regex("""[^A-Za-z0-9 _-]""")
    private val THEME_NAME_WHITESPACE = Regex("""\s+""")
    private val XML_COMMENT_REGEX = Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)
    private val XML_PATH_REGEX = Regex("""<path>\s*([^<]+?)\s*</path>""", RegexOption.IGNORE_CASE)
    private val XML_INCLUDE_REGEX = Regex(
        """<include\s+[^>]*name="([^"]+)"[^>]*displayName="([^"]+)"[^>]*>\s*([^<]+?)\s*</include>""",
        RegexOption.IGNORE_CASE
    )
    private val XML_SIMPLE_INCLUDE_REGEX = Regex(
        """<include(?:\s+[^>]*)?>\s*([^<]+?)\s*</include>""",
        RegexOption.IGNORE_CASE
    )
    private val XML_VARIABLES_BLOCK_REGEX = Regex(
        """<variables\b[^>]*>(.*?)</variables>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val XML_VAR_ENTRY_REGEX = Regex(
        """<([A-Za-z0-9_.-]+)>\s*([^<]*?)\s*</\1>"""
    )
    private val XML_VIEW_BLOCK_REGEX = Regex(
        """<view\s+[^>]*name="([^"]+)"[^>]*>(.*?)</view>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val XML_CAROUSEL_OR_GRID_REGEX = Regex(
        """<(?:carousel|grid)\b[^>]*>(.*?)</(?:carousel|grid)>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val XML_STATIC_IMAGE_REGEX = Regex(
        """<staticImage>\s*([^<]+?)\s*</staticImage>""",
        RegexOption.IGNORE_CASE
    )
    private val XML_IMAGE_BLOCK_REGEX = Regex(
        """<image\s+([^>]*)>(.*?)</image>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val XML_ATTR_NAME_REGEX = Regex("""name="([^"]+)"""", RegexOption.IGNORE_CASE)
    private val XML_SIZE_REGEX = Regex("""<(?:size|maxSize)>\s*([0-9.]+)\s+([0-9.]+)\s*</(?:size|maxSize)>""", RegexOption.IGNORE_CASE)
    private val XML_TILE_TRUE_REGEX = Regex("""<tile>\s*true\s*</tile>""", RegexOption.IGNORE_CASE)
    private val XML_VAR_REF_REGEX = Regex("""\$\{([A-Za-z0-9_.-]+)\}""")
    private val XML_COLOR_SCHEME_BLOCK_REGEX = Regex(
        """<colorScheme\s+[^>]*name="([^"]+)"[^>]*>(.*?)</colorScheme>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val XML_BG_ART_PATH_REGEX = Regex(
        """<backgroundArtPath>\s*([^<]+?)\s*</backgroundArtPath>""",
        RegexOption.IGNORE_CASE
    )
    private val XML_LABEL_REGEX = Regex(
        """<label(?:\s+[^>]*)?>\s*([^<]+?)\s*</label>""",
        RegexOption.IGNORE_CASE
    )
    private const val MAX_ZIP_FILES = 15_000
    private const val MAX_ZIP_ENTRY_BYTES = 100L * 1024L * 1024L
    private const val MAX_ZIP_TOTAL_BYTES = 1_024L * 1024L * 1024L

    fun hasLocalTheme(context: Context, themeName: String?): Boolean {
        if (themeName.isNullOrBlank()) return false
        val localRoot = localThemesRoot(context)
        return localRoot.listFiles()?.any {
            it.isDirectory && !it.name.startsWith(".") && it.name.equals(themeName, ignoreCase = true)
        } == true
    }

    fun localThemesRoot(context: Context): File =
        File(GameHubStorage.defaultRootDir(context), "themes").also { if (!it.exists()) it.mkdirs() }

    suspend fun importThemeZip(context: Context, zipUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        if (!importMutex.tryLock()) {
            return@withContext Result.failure(IllegalStateException("Theme import already in progress"))
        }
        _isImporting.value = true
        try {
            val (rawName, zipSizeBytes) = queryDisplayNameAndSize(context, zipUri)
            val fallbackThemeName = sanitizeThemeName(rawName ?: "esde_theme")
            _importProgress.value = ThemeImportProgress(
                themeName = fallbackThemeName,
                extractedFiles = 0,
                fraction = if (zipSizeBytes > 0L) 0f else null
            )
            val stream = context.contentResolver.openInputStream(zipUri)
                ?: return@withContext Result.failure(IllegalStateException("Cannot open zip"))
            val importedName = stream.use { input ->
                extractThemeZipToDir(
                    zipStream = input,
                    themesRoot = localThemesRoot(context),
                    fallbackThemeName = fallbackThemeName,
                    totalZipBytes = zipSizeBytes,
                    onProgress = { files, fraction ->
                        _importProgress.value = ThemeImportProgress(
                            themeName = fallbackThemeName,
                            extractedFiles = files,
                            fraction = fraction
                        )
                    }
                )
            }
            lastLoadedKey = null
            Result.success(importedName)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            _importProgress.value = null
            _isImporting.value = false
            importMutex.unlock()
        }
    }

    internal fun sanitizeThemeName(raw: String): String {
        val noExt = raw.substringBeforeLast('.')
            .removeSuffix("-main")
            .removeSuffix("-master")
            .replace(THEME_NAME_BAD_CHARS, " ")
            .replace(THEME_NAME_WHITESPACE, " ")
            .trim()
        return noExt.ifBlank { "Imported Theme" }
    }

    private class CountingInputStream(private val delegate: InputStream) : InputStream() {
        @Volatile
        var bytesRead: Long = 0L
            private set

        override fun read(): Int {
            val r = delegate.read()
            if (r >= 0) bytesRead++
            return r
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = delegate.read(b, off, len)
            if (n > 0) bytesRead += n
            return n
        }

        override fun close() = delegate.close()
    }

    internal fun extractThemeZipToDir(
        zipStream: InputStream,
        themesRoot: File,
        fallbackThemeName: String,
        totalZipBytes: Long = -1L,
        onProgress: ((extractedFiles: Int, fraction: Float?) -> Unit)? = null
    ): String {
        if (!themesRoot.exists()) themesRoot.mkdirs()
        val rootCanonical = themesRoot.canonicalPath + File.separator
        val safeFallback = sanitizeThemeName(fallbackThemeName)
        val tempDir = File(themesRoot, ".tmp_import_${java.util.UUID.randomUUID()}").apply { mkdirs() }
        val tempCanonical = tempDir.canonicalPath
        var extractedFiles = 0
        var totalBytes = 0L
        var lastEmitMs = 0L
        val buffer = ByteArray(16 * 1024)
        val counting = CountingInputStream(zipStream)

        fun emitProgress(force: Boolean = false) {
            if (onProgress == null) return
            val now = System.currentTimeMillis()
            if (!force && now - lastEmitMs < 80L) return
            lastEmitMs = now
            val frac = if (totalZipBytes > 0L) {
                (counting.bytesRead.toFloat() / totalZipBytes.toFloat()).coerceIn(0f, 0.99f)
            } else null
            onProgress(extractedFiles, frac)
        }

        try {
            ZipInputStream(counting).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val entryName = entry.name.replace('\\', '/')
                    if (entry.isDirectory || entryName.startsWith("__MACOSX/") || entryName.contains("/__MACOSX/") ||
                        entryName.split('/').any { it.startsWith(".") }
                    ) {
                        zis.closeEntry()
                        continue
                    }
                    val ext = GameLibraryUtils.fileExtension(entryName)
                    if (ext !in IMPORT_ALLOWED_EXTENSIONS) {
                        zis.closeEntry()
                        continue
                    }
                    if (extractedFiles >= MAX_ZIP_FILES) {
                        throw IllegalStateException("Theme archive exceeds maximum file count")
                    }
                    val outFile = File(tempDir, entryName)
                    if (!outFile.canonicalPath.startsWith(tempCanonical + File.separator)) {
                        zis.closeEntry()
                        continue
                    }
                    outFile.parentFile?.mkdirs()
                    var entryBytes = 0L
                    outFile.outputStream().use { out ->
                        while (true) {
                            val n = zis.read(buffer)
                            if (n <= 0) break
                            entryBytes += n
                            totalBytes += n
                            if (entryBytes > MAX_ZIP_ENTRY_BYTES || totalBytes > MAX_ZIP_TOTAL_BYTES) {
                                throw IllegalStateException("Theme archive exceeds maximum allowed size")
                            }
                            out.write(buffer, 0, n)
                        }
                    }
                    extractedFiles++
                    emitProgress()
                    zis.closeEntry()
                }
            }
            emitProgress(force = true)

            if (extractedFiles == 0) {
                throw IllegalStateException("No ES-DE theme assets found in ZIP")
            }

            // Unwrap single top-level directory if present (typical of GitHub/GitLab theme archives)
            val topChildren = tempDir.listFiles()?.filterNot { it.name.startsWith(".") } ?: emptyList()
            val (sourceDir, finalName) = if (topChildren.size == 1 && topChildren[0].isDirectory) {
                topChildren[0] to sanitizeThemeName(topChildren[0].name)
            } else {
                tempDir to safeFallback
            }

            val destDir = File(themesRoot, finalName)
            if (!destDir.canonicalPath.startsWith(rootCanonical)) {
                throw SecurityException("Invalid destination theme directory")
            }
            if (destDir.exists()) destDir.deleteRecursively()
            if (!sourceDir.renameTo(destDir)) {
                sourceDir.copyRecursively(destDir, overwrite = true)
            }
            return finalName
        } finally {
            if (tempDir.exists()) tempDir.deleteRecursively()
        }
    }

    suspend fun deleteImportedTheme(context: Context, themeName: String) = withContext(Dispatchers.IO) {
        val root = localThemesRoot(context)
        val dir = File(root, themeName)
        if (dir.canonicalPath.startsWith(root.canonicalPath + File.separator) && dir.exists()) {
            dir.deleteRecursively()
        }
        lastLoadedKey = null
    }

    suspend fun refreshThemes(
        context: Context,
        esDeTreeUriStr: String?,
        selectedThemeName: String?,
        force: Boolean = false
    ) {
        val key = "${esDeTreeUriStr.orEmpty()}|${selectedThemeName.orEmpty()}"
        if (!force && lastLoadedKey == key) return

        withContext(Dispatchers.IO) {
            val localRoot = localThemesRoot(context)
            val localThemeDirs = localRoot.listFiles()
                ?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.sortedBy { it.name.lowercase(Locale.ROOT) }
                ?: emptyList()
            val localNames = localThemeDirs.map { it.name }.toSet()
            _importedThemes.value = localNames

            // Also scan ES-DE/themes/ if accessible
            val safThemeDirs = if (!esDeTreeUriStr.isNullOrBlank()) {
                val treeUri = runCatching { Uri.parse(esDeTreeUriStr) }.getOrNull()
                if (treeUri != null) {
                    val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                    val themesDir = rootDocId?.let {
                        queryChildren(context, treeUri, it).firstOrNull { c -> c.isDirectory && c.name.equals("themes", ignoreCase = true) }
                    }
                    themesDir?.let { td ->
                        queryChildren(context, treeUri, td.docId)
                            .filter { it.isDirectory && !it.name.startsWith(".") }
                            .map { treeUri to it }
                    } ?: emptyList()
                } else emptyList()
            } else emptyList()

            val allNames = (localNames + safThemeDirs.map { it.second.name })
                .distinctBy { it.lowercase(Locale.ROOT) }
                .sortedBy { it.lowercase(Locale.ROOT) }
            _availableThemes.value = allNames

            if (selectedThemeName.isNullOrBlank()) {
                _activeAssets.value = EsDeThemeAssets()
                return@withContext
            }

            // 0. Built-in bundled SVG packs (undeletable)
            if (selectedThemeName.equals(BUILTIN_THEME_MONOCHROME, ignoreCase = true)) {
                _activeAssets.value = loadBuiltInAssetLogos(context, "hub_themes/monochrome")
                return@withContext
            }
            if (selectedThemeName.equals(BUILTIN_THEME_COLOR, ignoreCase = true) ||
                selectedThemeName.equals(LEGACY_BUILTIN_THEME_SIMPLE, ignoreCase = true)
            ) {
                _activeAssets.value = loadBuiltInAssetLogos(context, "hub_themes/color")
                return@withContext
            }

            // 1. Prefer local imported theme in PocketHub/themes/<name>
            val localMatch = localThemeDirs.firstOrNull { it.name.equals(selectedThemeName, ignoreCase = true) }
            if (localMatch != null) {
                _activeAssets.value = scanLocalThemeDir(localMatch)
                return@withContext
            }

            // 2. Fallback to ES-DE/themes/<name>
            val safMatch = safThemeDirs.firstOrNull { it.second.name.equals(selectedThemeName, ignoreCase = true) }
            if (safMatch != null) {
                _activeAssets.value = scanSafThemeDir(context, safMatch.first, safMatch.second)
                return@withContext
            }

            // Selected external theme is not installed on this device: fall back to the default built-in theme
            // (Monochrome Classics) rather than dropping to Pocket Type.
            _activeAssets.value = loadBuiltInAssetLogos(context, "hub_themes/monochrome")
        }
        lastLoadedKey = key
    }

    internal fun isLogoFolderName(dirName: String): Boolean {
        val lower = dirName.lowercase(Locale.ROOT)
        if (lower in setOf("logos", "logo", "systemlogos", "marquees", "wheel", "icons", "systemicons")) return true
        return lower.startsWith("logo-") || lower.startsWith("logos-") ||
            lower.startsWith("logo_") || lower.startsWith("logos_") ||
            lower.endsWith("-logo") || lower.endsWith("-logos") ||
            lower.endsWith("_logo") || lower.endsWith("_logos") ||
            lower.contains("systemlogo") || lower.contains("system-logo") || lower.contains("system_logo")
    }

    internal fun isBackgroundFolderName(dirName: String): Boolean {
        val lower = dirName.lowercase(Locale.ROOT)
        if (lower in setOf("backgrounds", "background", "fanart", "wallpapers", "wallpaper")) return true
        return lower.startsWith("background-") || lower.startsWith("backgrounds-") ||
            lower.startsWith("bg-") ||
            lower.endsWith("-bg") || lower.endsWith("-background") || lower.endsWith("-backgrounds")
    }

    internal fun isAmbiguousArtworkFolderName(dirName: String): Boolean {
        val lower = dirName.lowercase(Locale.ROOT)
        if (lower in setOf("artwork", "art", "systemart")) return true
        return lower.startsWith("art-") || lower.startsWith("artwork-") ||
            lower.endsWith("-art") || lower.endsWith("-artwork")
    }

    private data class ThemeXmlHints(
        val logoDirs: Set<String> = emptySet(),
        val bgDirs: Set<String> = emptySet(),
        val defaultBgFile: File? = null
    )

    private fun parseThemeXmlHints(themeDir: File): ThemeXmlHints {
        val themeCanonical = runCatching { themeDir.canonicalPath + File.separator }.getOrNull() ?: return ThemeXmlHints()
        fun isInsideTheme(file: File): Boolean =
            runCatching { file.canonicalPath.startsWith(themeCanonical) }.getOrDefault(false)

        val variables = linkedMapOf<String, String>()
        val viewBlocks = mutableListOf<String>()
        val visitedXmls = mutableSetOf<String>()

        fun collectXml(xmlFile: File, depth: Int) {
            if (depth > 2 || !xmlFile.isFile || !isInsideTheme(xmlFile) || xmlFile.length() > 2L * 1024L * 1024L) return
            val canonical = runCatching { xmlFile.canonicalPath }.getOrNull() ?: return
            if (!visitedXmls.add(canonical)) return
            val raw = runCatching { xmlFile.readText() }.getOrNull() ?: return
            val clean = XML_COMMENT_REGEX.replace(raw, "")

            for (vBlock in XML_VARIABLES_BLOCK_REGEX.findAll(clean)) {
                for (entry in XML_VAR_ENTRY_REGEX.findAll(vBlock.groupValues[1])) {
                    val key = entry.groupValues[1].trim()
                    val value = entry.groupValues[2].trim()
                    if (key.isNotEmpty() && key !in variables) {
                        variables[key] = value
                    }
                }
            }

            for (viewMatch in XML_VIEW_BLOCK_REGEX.findAll(clean)) {
                val viewNames = viewMatch.groupValues[1].lowercase(Locale.ROOT).split(',').map { it.trim() }
                if ("system" in viewNames) {
                    viewBlocks.add(viewMatch.groupValues[2])
                }
            }

            for (inc in XML_SIMPLE_INCLUDE_REGEX.findAll(clean)) {
                val rawInc = inc.groupValues[1].trim()
                if (rawInc.contains("$") || rawInc.lowercase(Locale.ROOT).contains("background")) continue
                val rel = rawInc.removePrefix("./").removePrefix("/")
                collectXml(File(themeDir, rel), depth + 1)
            }
        }

        collectXml(File(themeDir, "theme.xml"), depth = 0)
        if (viewBlocks.isEmpty()) return ThemeXmlHints()

        fun expandVars(input: String): String {
            var cur = input.trim()
            repeat(4) {
                var changed = false
                cur = XML_VAR_REF_REGEX.replace(cur) { m ->
                    val k = m.groupValues[1]
                    if (k.startsWith("system.", ignoreCase = true)) {
                        m.value
                    } else {
                        val replacement = variables[k]
                        if (replacement != null) {
                            changed = true
                            replacement
                        } else m.value
                    }
                }
                if (!changed) return cur
            }
            return cur
        }

        fun resolveSystemPatternDir(expandedPath: String): String? {
            if (!expandedPath.contains("\${system.", ignoreCase = true)) return null
            val beforeVar = expandedPath.substringBefore("\${system.").removePrefix("./").removePrefix("/")
            val relDir = beforeVar.substringBeforeLast('/', "").trimEnd('/')
            if (relDir.isEmpty()) return null
            val dir = File(themeDir, relDir)
            if (!dir.isDirectory || !isInsideTheme(dir)) return null
            return runCatching { dir.canonicalPath }.getOrNull()
        }

        val logoDirs = linkedSetOf<String>()
        val bgDirs = linkedSetOf<String>()
        var defaultBgFile: File? = null

        for (block in viewBlocks) {
            // 1. <carousel> / <grid> <staticImage> defines system logos/icons in ES-DE 3.x
            for (cMatch in XML_CAROUSEL_OR_GRID_REGEX.findAll(block)) {
                val body = cMatch.groupValues[1]
                for (sMatch in XML_STATIC_IMAGE_REGEX.findAll(body)) {
                    val expanded = expandVars(sMatch.groupValues[1])
                    resolveSystemPatternDir(expanded)?.let { logoDirs.add(it) }
                }
            }

            // 2. <image> elements in system view
            for (imgMatch in XML_IMAGE_BLOCK_REGEX.findAll(block)) {
                val attrs = imgMatch.groupValues[1]
                val body = imgMatch.groupValues[2]
                val pathRaw = XML_PATH_REGEX.find(body)?.groupValues?.get(1) ?: continue
                val expanded = expandVars(pathRaw)
                val imgName = XML_ATTR_NAME_REGEX.find(attrs)?.groupValues?.get(1)?.lowercase(Locale.ROOT).orEmpty()
                val isTiled = XML_TILE_TRUE_REGEX.containsMatchIn(body)
                val sizeMatch = XML_SIZE_REGEX.find(body)
                val isFullScreen = if (sizeMatch != null) {
                    val w = sizeMatch.groupValues[1].toFloatOrNull() ?: 0f
                    val h = sizeMatch.groupValues[2].toFloatOrNull() ?: 0f
                    w >= 0.85f && h >= 0.85f
                } else false

                val isBgName = imgName.contains("background") || imgName.contains("wallpaper") ||
                    imgName.contains("backdrop") || imgName == "bg" || imgName.endsWith("-bg") || imgName.startsWith("bg-")
                val isLogoName = !isBgName && (imgName.contains("logo") || imgName.contains("marquee") ||
                    imgName.contains("wheel") || imgName.contains("icon"))

                if (expanded.contains("\${system.", ignoreCase = true)) {
                    val dirPath = resolveSystemPatternDir(expanded) ?: continue
                    if (isLogoName) {
                        logoDirs.add(dirPath)
                    } else if ((isBgName || isFullScreen) && !isTiled) {
                        bgDirs.add(dirPath)
                    }
                } else if ((isBgName || isFullScreen) && !isTiled && !expanded.contains("$")) {
                    val rel = expanded.removePrefix("./").removePrefix("/")
                    val candidate = File(themeDir, rel)
                    if (candidate.isFile && isInsideTheme(candidate) &&
                        GameLibraryUtils.fileExtension(candidate.name) in BG_EXTENSIONS &&
                        candidate.length() >= 8_192L &&
                        defaultBgFile == null
                    ) {
                        defaultBgFile = candidate
                    }
                }
            }
        }

        // If a directory was claimed as a carousel/logo dir, never also treat it as a background dir.
        bgDirs.removeAll(logoDirs)
        return ThemeXmlHints(logoDirs = logoDirs, bgDirs = bgDirs, defaultBgFile = defaultBgFile)
    }

    private fun themeAssetPriority(fileName: String, canonicalSysId: String, isLogo: Boolean): Int {
        val base = GameLibraryUtils.romBaseName(fileName).lowercase(Locale.ROOT)
        val isExact = base == canonicalSysId.lowercase(Locale.ROOT) ||
            (canonicalSysId == "all" && base == "auto-allgames") ||
            (canonicalSysId == "favorites" && base == "auto-favorites") ||
            (canonicalSysId == "recents" && base == "auto-lastplayed")
        val exactScore = if (isExact) 10 else 1
        val svgBonus = if (isLogo && fileName.endsWith(".svg", ignoreCase = true)) 2 else 0
        return exactScore + svgBonus
    }

    internal fun scanLocalThemeDir(themeDir: File): EsDeThemeAssets {
        val logos = mutableMapOf<String, String>()
        val logoScores = mutableMapOf<String, Int>()
        val backgrounds = mutableMapOf<String, String>()
        val bgScores = mutableMapOf<String, Int>()
        var defaultBg: File? = null
        var defaultBgPriority = Int.MAX_VALUE
        val xmlHints = parseThemeXmlHints(themeDir)

        fun considerDefaultBg(file: File) {
            if (!file.isFile || GameLibraryUtils.fileExtension(file.name) !in BG_EXTENSIONS) return
            if (file.length() < 8_192L) return // Ignore tiny spacers/icons like space.png
            val base = GameLibraryUtils.romBaseName(file.name).lowercase(Locale.ROOT)
            val priority = when {
                base == "fullscreen-default" || base == "background" || base == "wallpaper" || base == "default" -> 0
                base.startsWith("fullscreen-") -> 1
                base.startsWith("background") || base.startsWith("wallpaper") -> 2
                else -> return
            }
            if (priority < defaultBgPriority) {
                defaultBgPriority = priority
                defaultBg = file
            }
        }

        fun scanDir(dir: File, isLogo: Boolean) {
            val allowed = if (isLogo) LOGO_EXTENSIONS else BG_EXTENSIONS
            val target = if (isLogo) logos else backgrounds
            val scores = if (isLogo) logoScores else bgScores
            dir.listFiles()
                ?.filter { it.isFile && GameLibraryUtils.fileExtension(it.name) in allowed }
                ?.forEach { file ->
                    val sys = resolveThemeSystemId(GameLibraryUtils.romBaseName(file.name))
                    if (sys != null) {
                        val score = themeAssetPriority(file.name, sys, isLogo)
                        val prev = scores[sys] ?: -1
                        if (score > prev) {
                            target[sys] = file.toURI().toString()
                            scores[sys] = score
                        }
                    } else if (!isLogo) {
                        considerDefaultBg(file)
                    }
                }
        }

        val (variants, variantDirs) = parseBackgroundSubsetsWithDirs(themeDir)

        // 1. Scan directories explicitly classified by theme.xml first
        xmlHints.logoDirs.forEach { path -> scanDir(File(path), isLogo = true) }
        xmlHints.bgDirs.filterNot { it in variantDirs }.forEach { path -> scanDir(File(path), isLogo = false) }

        val ambiguousArtDirs = mutableListOf<File>()

        // 2. Walk up to depth 6 for folder-name fallback, skipping hidden dirs (.screenshots, .git, etc.)
        //    and directories already classified by theme.xml or <colorScheme> wallpaper variants.
        themeDir.walkTopDown()
            .onEnter { dir -> dir == themeDir || !dir.name.startsWith(".") }
            .maxDepth(6)
            .filter { it.isDirectory }
            .forEach { dir ->
                val canonical = runCatching { dir.canonicalPath }.getOrNull()
                if (canonical != null && (canonical in xmlHints.logoDirs || canonical in xmlHints.bgDirs || canonical in variantDirs)) {
                    return@forEach
                }
                val lower = dir.name.lowercase(Locale.ROOT)
                when {
                    isLogoFolderName(lower) -> scanDir(dir, isLogo = true)
                    isBackgroundFolderName(lower) -> scanDir(dir, isLogo = false)
                    isAmbiguousArtworkFolderName(lower) -> ambiguousArtDirs.add(dir)
                    lower == "default" || lower == "images" || dir == themeDir -> {
                        dir.listFiles()?.forEach { considerDefaultBg(it) }
                    }
                }
            }

        // 3. Classify ambiguous artwork/ folders safely: if no logos were found elsewhere, treat as logos;
        //    only treat as backgrounds when logos already came from a dedicated logos folder.
        if (ambiguousArtDirs.isNotEmpty()) {
            val treatAsLogo = logos.isEmpty()
            ambiguousArtDirs.forEach { dir -> scanDir(dir, isLogo = treatAsLogo) }
        }

        // 4. Per-system subfolders (<theme>/<system>/logo.* & background.*)
        themeDir.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }?.forEach { dir ->
            val sysId = resolveThemeSystemId(dir.name) ?: return@forEach
            val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
            if (sysId !in logos) {
                files.firstOrNull {
                    GameLibraryUtils.romBaseName(it.name).equals("logo", ignoreCase = true) &&
                        GameLibraryUtils.fileExtension(it.name) in LOGO_EXTENSIONS
                }?.let { logos[sysId] = it.toURI().toString() }
            }
            if (sysId !in backgrounds) {
                files.firstOrNull {
                    val b = GameLibraryUtils.romBaseName(it.name).lowercase(Locale.ROOT)
                    (b == "background" || b == "fanart" || b == "artwork") &&
                        GameLibraryUtils.fileExtension(it.name) in BG_EXTENSIONS
                }?.let { backgrounds[sysId] = it.toURI().toString() }
            }
        }

        return EsDeThemeAssets(
            themeName = themeDir.name,
            systemLogos = logos,
            systemBackgrounds = backgrounds,
            defaultBackgroundUri = variants.firstOrNull()?.imageUri
                ?: xmlHints.defaultBgFile?.toURI()?.toString()
                ?: defaultBg?.toURI()?.toString(),
            backgroundVariants = variants,
            isImportedLocal = true
        )
    }

    internal fun parseBackgroundSubsets(themeDir: File): List<ThemeBackgroundVariant> =
        parseBackgroundSubsetsWithDirs(themeDir).first

    private fun parseBackgroundSubsetsWithDirs(themeDir: File): Pair<List<ThemeBackgroundVariant>, Set<String>> {
        val result = mutableListOf<ThemeBackgroundVariant>()
        val seenIds = mutableSetOf<String>()
        val seenImgPaths = mutableSetOf<String>()
        val variantDirs = linkedSetOf<String>()
        val themeCanonical = runCatching { themeDir.canonicalPath + File.separator }.getOrNull()
            ?: return emptyList<ThemeBackgroundVariant>() to emptySet()

        fun isInsideTheme(file: File): Boolean =
            runCatching { file.canonicalPath.startsWith(themeCanonical) }.getOrDefault(false)

        fun resolveImagePath(rawPath: String): File? {
            if (rawPath.contains("$")) return null
            val rel = rawPath.removePrefix("./").removePrefix("/")
            val direct = File(themeDir, rel)
            if (direct.isFile && isInsideTheme(direct) &&
                GameLibraryUtils.fileExtension(direct.name) in BG_EXTENSIONS &&
                direct.length() >= 8_192L
            ) {
                return direct
            }
            // ES-DE 3.x <backgroundArtPath> often omits the extension (e.g. ./wallpapers/dark)
            for (ext in listOf("webp", "png", "jpg", "jpeg")) {
                val candidate = File(themeDir, "$rel.$ext")
                if (candidate.isFile && isInsideTheme(candidate) && candidate.length() >= 8_192L) {
                    return candidate
                }
            }
            return null
        }

        fun resolveImageFromSubsetXml(xmlFile: File): File? {
            if (!xmlFile.isFile || !isInsideTheme(xmlFile) || xmlFile.length() > 2L * 1024L * 1024L) return null
            val text = runCatching { xmlFile.readText() }.getOrNull() ?: return null
            val clean = XML_COMMENT_REGEX.replace(text, "")
            for (m in XML_PATH_REGEX.findAll(clean)) {
                val candidate = resolveImagePath(m.groupValues[1].trim())
                if (candidate != null) return candidate
            }
            return null
        }

        fun formatVariantLabel(id: String): String = id
            .replace('-', ' ')
            .replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word.length <= 4 && word.lowercase(Locale.ROOT) in setOf("nes", "snes", "dmg", "gb", "gbc", "gba", "psx", "ps1", "ps2", "psp", "n64")) {
                    word.uppercase(Locale.ROOT)
                } else {
                    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                }
            }

        // 0. Parse capabilities.xml for friendly <colorScheme> labels if present
        val schemeLabels = mutableMapOf<String, String>()
        val capXml = File(themeDir, "capabilities.xml")
        if (capXml.isFile && isInsideTheme(capXml) && capXml.length() <= 2L * 1024L * 1024L) {
            val capClean = runCatching { XML_COMMENT_REGEX.replace(capXml.readText(), "") }.getOrNull().orEmpty()
            for (cs in XML_COLOR_SCHEME_BLOCK_REGEX.findAll(capClean)) {
                val name = cs.groupValues[1].trim().lowercase(Locale.ROOT)
                val label = XML_LABEL_REGEX.find(cs.groupValues[2])?.groupValues?.get(1)?.trim()
                if (!label.isNullOrBlank()) {
                    // Strip bracketed prefixes like "[Capsule] Dark" -> "Dark"
                    val cleanLabel = label.replace(Regex("""^\[[^]]+]\s*"""), "").trim()
                    if (cleanLabel.isNotBlank()) schemeLabels[name] = cleanLabel
                }
            }
        }

        // 1. Parse <include> subset entries from theme.xml (e.g. TechDweeb _inc/subsets/backgrounds/*.xml)
        val themeXml = File(themeDir, "theme.xml")
        val themeXmlClean = if (themeXml.isFile && isInsideTheme(themeXml) && themeXml.length() <= 2L * 1024L * 1024L) {
            runCatching { XML_COMMENT_REGEX.replace(themeXml.readText(), "") }.getOrNull().orEmpty()
        } else ""

        if (themeXmlClean.isNotEmpty()) {
            for (m in XML_INCLUDE_REGEX.findAll(themeXmlClean)) {
                val id = m.groupValues[1].trim()
                val displayName = m.groupValues[2].trim()
                val relXml = m.groupValues[3].trim().removePrefix("./").removePrefix("/")
                if (!relXml.lowercase(Locale.ROOT).contains("background")) continue
                val xmlFile = File(themeDir, relXml)
                if (!isInsideTheme(xmlFile)) continue
                val imgFile = resolveImageFromSubsetXml(xmlFile) ?: continue
                val imgCanonical = runCatching { imgFile.canonicalPath }.getOrNull() ?: continue
                if (seenIds.add(id.lowercase(Locale.ROOT)) && seenImgPaths.add(imgCanonical)) {
                    imgFile.parentFile?.canonicalPath?.let { variantDirs.add(it) }
                    result.add(ThemeBackgroundVariant(id = id, displayName = displayName, imageUri = imgFile.toURI().toString()))
                }
            }
        }

        // 2. Parse ES-DE 3.x <colorScheme> blocks with <backgroundArtPath> (e.g. canvas-es-de colors.xml)
        val colorSchemeXmlFiles = buildList {
            if (themeXml.isFile) add(themeXml)
            for (inc in XML_SIMPLE_INCLUDE_REGEX.findAll(themeXmlClean)) {
                val rawInc = inc.groupValues[1].trim()
                if (rawInc.contains("$")) continue
                val rel = rawInc.removePrefix("./").removePrefix("/")
                val f = File(themeDir, rel)
                if (f.isFile && isInsideTheme(f) && f.length() <= 2L * 1024L * 1024L) add(f)
            }
        }.distinctBy { runCatching { it.canonicalPath }.getOrNull() }

        for (xmlFile in colorSchemeXmlFiles) {
            val clean = if (xmlFile == themeXml) themeXmlClean
            else runCatching { XML_COMMENT_REGEX.replace(xmlFile.readText(), "") }.getOrNull().orEmpty()
            for (cs in XML_COLOR_SCHEME_BLOCK_REGEX.findAll(clean)) {
                val bgPathRaw = XML_BG_ART_PATH_REGEX.find(cs.groupValues[2])?.groupValues?.get(1)?.trim() ?: continue
                val imgFile = resolveImagePath(bgPathRaw) ?: continue
                val imgCanonical = runCatching { imgFile.canonicalPath }.getOrNull() ?: continue
                if (!seenImgPaths.add(imgCanonical)) continue
                val firstSchemeName = cs.groupValues[1].split(',').firstOrNull()?.trim().orEmpty()
                val id = GameLibraryUtils.romBaseName(imgFile.name).ifBlank { firstSchemeName }
                if (seenIds.add(id.lowercase(Locale.ROOT))) {
                    imgFile.parentFile?.canonicalPath?.let { variantDirs.add(it) }
                    val label = schemeLabels[firstSchemeName.lowercase(Locale.ROOT)]
                        ?: schemeLabels[id.lowercase(Locale.ROOT)]
                        ?: formatVariantLabel(id)
                    result.add(ThemeBackgroundVariant(id = id, displayName = label, imageUri = imgFile.toURI().toString()))
                }
            }
        }

        // 3. Fallback: scan _inc/subsets/backgrounds/*.xml directly if any weren't listed in theme.xml
        val bgSubsetsDir = File(themeDir, "_inc/subsets/backgrounds")
        if (bgSubsetsDir.isDirectory) {
            bgSubsetsDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".xml", ignoreCase = true) }
                ?.sortedBy { it.name.lowercase(Locale.ROOT) }
                ?.forEach { xmlFile ->
                    val imgFile = resolveImageFromSubsetXml(xmlFile) ?: return@forEach
                    val imgCanonical = runCatching { imgFile.canonicalPath }.getOrNull() ?: return@forEach
                    val id = GameLibraryUtils.romBaseName(xmlFile.name)
                        .removePrefix("background-art-")
                        .removePrefix("background-")
                    if (seenIds.add(id.lowercase(Locale.ROOT)) && seenImgPaths.add(imgCanonical)) {
                        imgFile.parentFile?.canonicalPath?.let { variantDirs.add(it) }
                        result.add(ThemeBackgroundVariant(id = id, displayName = formatVariantLabel(id), imageUri = imgFile.toURI().toString()))
                    }
                }
        }

        return result to variantDirs
    }

    private fun scanSafThemeDir(context: Context, treeUri: Uri, targetTheme: SafChild): EsDeThemeAssets {
        val logos = mutableMapOf<String, String>()
        val logoScores = mutableMapOf<String, Int>()
        val backgrounds = mutableMapOf<String, String>()
        val bgScores = mutableMapOf<String, Int>()

        fun scanMediaDir(dirDocId: String, isLogo: Boolean) {
            val allowed = if (isLogo) LOGO_EXTENSIONS else BG_EXTENSIONS
            val target = if (isLogo) logos else backgrounds
            val scores = if (isLogo) logoScores else bgScores
            queryChildren(context, treeUri, dirDocId)
                .filter { !it.isDirectory && GameLibraryUtils.fileExtension(it.name) in allowed }
                .forEach { file ->
                    val sys = resolveThemeSystemId(GameLibraryUtils.romBaseName(file.name)) ?: return@forEach
                    val score = themeAssetPriority(file.name, sys, isLogo)
                    val prev = scores[sys] ?: -1
                    if (score > prev) {
                        target[sys] = file.uri.toString()
                        scores[sys] = score
                    }
                }
        }

        val themeChildren = queryChildren(context, treeUri, targetTheme.docId).filter { it.isDirectory }
        val incDir = themeChildren.firstOrNull { it.name.equals("_inc", ignoreCase = true) }
        val searchContainers = buildList {
            if (incDir != null) {
                val incChildren = queryChildren(context, treeUri, incDir.docId).filter { it.isDirectory }
                addAll(incChildren)
                incChildren.firstOrNull { it.name.equals("systems", ignoreCase = true) }?.let { sysDir ->
                    addAll(queryChildren(context, treeUri, sysDir.docId).filter { it.isDirectory })
                }
            }
            addAll(themeChildren)
            themeChildren.firstOrNull { it.name.equals("systems", ignoreCase = true) }?.let { sysDir ->
                addAll(queryChildren(context, treeUri, sysDir.docId).filter { it.isDirectory })
            }
        }

        for (dir in searchContainers) {
            when {
                isLogoFolderName(dir.name) -> scanMediaDir(dir.docId, isLogo = true)
                isBackgroundFolderName(dir.name) -> scanMediaDir(dir.docId, isLogo = false)
            }
        }

        return EsDeThemeAssets(
            themeName = targetTheme.name,
            systemLogos = logos,
            systemBackgrounds = backgrounds,
            isImportedLocal = false
        )
    }

    internal fun resolveThemeSystemId(token: String): String? {
        val sys = GameLibraryUtils.resolveSystemForFolder(token)
        if (sys != null) return sys.id
        return when (GameLibraryUtils.normalizeFolderToken(token)) {
            "android", "androidgames", "androidapps" -> GameSystem.ANDROID.id
            "autoallgames", "allgames", "all" -> "all"
            "autofavorites", "favorites" -> "favorites"
            "autolastplayed", "lastplayed", "recents", "recent" -> "recents"
            else -> null
        }
    }

    private fun queryDisplayNameAndSize(context: Context, uri: Uri): Pair<String?, Long> = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { c ->
            if (c.moveToFirst()) {
                val name = c.getString(0)
                val size = if (!c.isNull(1)) c.getLong(1) else -1L
                name to size
            } else null to -1L
        } ?: (null to -1L)
    }.getOrDefault(null to -1L)

    private data class SafChild(
        val docId: String,
        val name: String,
        val isDirectory: Boolean,
        val uri: Uri
    )

    private fun queryChildren(context: Context, treeUri: Uri, parentDocId: String): List<SafChild> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val result = mutableListOf<SafChild>()
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                if (idIdx < 0 || nameIdx < 0) return@use
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    result.add(
                        SafChild(
                            docId = docId,
                            name = name,
                            isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                            uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        )
                    )
                }
            }
        }
        return result
    }
}
