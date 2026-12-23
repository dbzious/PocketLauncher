package com.pocketlauncher.data.games

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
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
    private const val MAX_ZIP_FILES = 2_000
    private const val MAX_ZIP_ENTRY_BYTES = 25L * 1024L * 1024L
    private const val MAX_ZIP_TOTAL_BYTES = 200L * 1024L * 1024L

    fun localThemesRoot(context: Context): File =
        File(GameHubStorage.defaultRootDir(context), "themes").also { if (!it.exists()) it.mkdirs() }

    suspend fun importThemeZip(context: Context, zipUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        if (!importMutex.tryLock()) {
            return@withContext Result.failure(IllegalStateException("Theme import already in progress"))
        }
        _isImporting.value = true
        try {
            val rawName = queryDisplayName(context, zipUri) ?: "esde_theme"
            val fallbackThemeName = sanitizeThemeName(rawName)
            val stream = context.contentResolver.openInputStream(zipUri)
                ?: return@withContext Result.failure(IllegalStateException("Cannot open zip"))
            val importedName = stream.use { input ->
                extractThemeZipToDir(input, localThemesRoot(context), fallbackThemeName)
            }
            lastLoadedKey = null
            Result.success(importedName)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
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

    internal fun extractThemeZipToDir(
        zipStream: InputStream,
        themesRoot: File,
        fallbackThemeName: String
    ): String {
        if (!themesRoot.exists()) themesRoot.mkdirs()
        val rootCanonical = themesRoot.canonicalPath + File.separator
        val safeFallback = sanitizeThemeName(fallbackThemeName)
        val tempDir = File(themesRoot, ".tmp_import_${java.util.UUID.randomUUID()}").apply { mkdirs() }
        val tempCanonical = tempDir.canonicalPath
        var extractedFiles = 0
        var totalBytes = 0L
        val buffer = ByteArray(8 * 1024)

        try {
            ZipInputStream(zipStream).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val entryName = entry.name.replace('\\', '/')
                    if (entry.isDirectory || entryName.startsWith("__MACOSX/") || entryName.contains("/__MACOSX/") || entryName.startsWith(".")) {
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
                    zis.closeEntry()
                }
            }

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

            _activeAssets.value = EsDeThemeAssets()
        }
        lastLoadedKey = key
    }

    internal fun isLogoFolderName(dirName: String): Boolean {
        val lower = dirName.lowercase(Locale.ROOT)
        if (lower in setOf("logos", "logo", "systemlogos", "marquees", "wheel")) return true
        return lower.startsWith("logo-") || lower.startsWith("logos-") ||
            lower.startsWith("logo_") || lower.startsWith("logos_") ||
            lower.endsWith("-logo") || lower.endsWith("-logos") ||
            lower.endsWith("_logo") || lower.endsWith("_logos") ||
            lower.contains("systemlogo") || lower.contains("system-logo") || lower.contains("system_logo")
    }

    internal fun isBackgroundFolderName(dirName: String): Boolean {
        val lower = dirName.lowercase(Locale.ROOT)
        if (lower in setOf("backgrounds", "background", "artwork", "fanart", "art", "wallpapers", "wallpaper", "systemart")) return true
        return lower.startsWith("background-") || lower.startsWith("backgrounds-") ||
            lower.startsWith("bg-") || lower.startsWith("art-") || lower.startsWith("artwork-") ||
            lower.endsWith("-bg") || lower.endsWith("-background") || lower.endsWith("-backgrounds") ||
            lower.endsWith("-art") || lower.endsWith("-artwork")
    }

    internal fun scanLocalThemeDir(themeDir: File): EsDeThemeAssets {
        val logos = mutableMapOf<String, String>()
        val backgrounds = mutableMapOf<String, String>()
        var defaultBg: File? = null
        var defaultBgPriority = Int.MAX_VALUE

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
            dir.listFiles()
                ?.filter { it.isFile && GameLibraryUtils.fileExtension(it.name) in allowed }
                ?.forEach { file ->
                    val sys = resolveThemeSystemId(GameLibraryUtils.romBaseName(file.name))
                    if (sys != null) {
                        if (sys !in target || (isLogo && file.name.endsWith(".svg", ignoreCase = true))) {
                            target[sys] = Uri.fromFile(file).toString()
                        }
                    } else if (!isLogo) {
                        considerDefaultBg(file)
                    }
                }
        }

        // Walk up to depth 6 to find logos/backgrounds/artwork/default folders inside any ES-DE theme layout
        themeDir.walkTopDown().maxDepth(6).filter { it.isDirectory }.forEach { dir ->
            val lower = dir.name.lowercase(Locale.ROOT)
            when {
                isLogoFolderName(lower) -> scanDir(dir, isLogo = true)
                isBackgroundFolderName(lower) -> scanDir(dir, isLogo = false)
                lower == "default" || lower == "images" || dir == themeDir -> {
                    dir.listFiles()?.forEach { considerDefaultBg(it) }
                }
            }
        }

        // Per-system subfolders (<theme>/<system>/logo.* & background.*)
        themeDir.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
            val sysId = resolveThemeSystemId(dir.name) ?: return@forEach
            val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
            if (sysId !in logos) {
                files.firstOrNull {
                    GameLibraryUtils.romBaseName(it.name).equals("logo", ignoreCase = true) &&
                        GameLibraryUtils.fileExtension(it.name) in LOGO_EXTENSIONS
                }?.let { logos[sysId] = Uri.fromFile(it).toString() }
            }
            if (sysId !in backgrounds) {
                files.firstOrNull {
                    val b = GameLibraryUtils.romBaseName(it.name).lowercase(Locale.ROOT)
                    (b == "background" || b == "fanart" || b == "artwork") &&
                        GameLibraryUtils.fileExtension(it.name) in BG_EXTENSIONS
                }?.let { backgrounds[sysId] = Uri.fromFile(it).toString() }
            }
        }

        val variants = parseBackgroundSubsets(themeDir)

        return EsDeThemeAssets(
            themeName = themeDir.name,
            systemLogos = logos,
            systemBackgrounds = backgrounds,
            defaultBackgroundUri = variants.firstOrNull()?.imageUri ?: defaultBg?.let { Uri.fromFile(it).toString() },
            backgroundVariants = variants,
            isImportedLocal = true
        )
    }

    internal fun parseBackgroundSubsets(themeDir: File): List<ThemeBackgroundVariant> {
        val result = mutableListOf<ThemeBackgroundVariant>()
        val seenIds = mutableSetOf<String>()
        val themeCanonical = runCatching { themeDir.canonicalPath + File.separator }.getOrNull() ?: return emptyList()

        fun isInsideTheme(file: File): Boolean =
            runCatching { file.canonicalPath.startsWith(themeCanonical) }.getOrDefault(false)

        fun resolveImageFromSubsetXml(xmlFile: File): File? {
            if (!xmlFile.isFile || !isInsideTheme(xmlFile) || xmlFile.length() > 2L * 1024L * 1024L) return null
            val text = runCatching { xmlFile.readText() }.getOrNull() ?: return null
            val clean = XML_COMMENT_REGEX.replace(text, "")
            for (m in XML_PATH_REGEX.findAll(clean)) {
                val rawPath = m.groupValues[1].trim()
                if (rawPath.contains("$")) continue
                val rel = rawPath.removePrefix("./").removePrefix("/")
                val candidate = File(themeDir, rel)
                if (!isInsideTheme(candidate)) continue
                val ext = GameLibraryUtils.fileExtension(candidate.name)
                if (candidate.isFile && ext in BG_EXTENSIONS && candidate.length() >= 8_192L) {
                    return candidate
                }
            }
            return null
        }

        // 1. Parse <include> entries from theme.xml (preserves author display names like "Blue Goo", "DMG Dungeon")
        val themeXml = File(themeDir, "theme.xml")
        if (themeXml.isFile && isInsideTheme(themeXml) && themeXml.length() <= 2L * 1024L * 1024L) {
            val xmlText = runCatching { XML_COMMENT_REGEX.replace(themeXml.readText(), "") }.getOrNull().orEmpty()
            for (m in XML_INCLUDE_REGEX.findAll(xmlText)) {
                val id = m.groupValues[1].trim()
                val displayName = m.groupValues[2].trim()
                val relXml = m.groupValues[3].trim().removePrefix("./").removePrefix("/")
                if (!relXml.lowercase(Locale.ROOT).contains("background")) continue
                val xmlFile = File(themeDir, relXml)
                if (!isInsideTheme(xmlFile)) continue
                val imgFile = resolveImageFromSubsetXml(xmlFile) ?: continue
                if (seenIds.add(id.lowercase(Locale.ROOT))) {
                    result.add(ThemeBackgroundVariant(id = id, displayName = displayName, imageUri = imgFile.toURI().toString()))
                }
            }
        }

        // 2. Fallback: scan _inc/subsets/backgrounds/*.xml directly if any weren't listed in theme.xml
        val bgSubsetsDir = File(themeDir, "_inc/subsets/backgrounds")
        if (bgSubsetsDir.isDirectory) {
            bgSubsetsDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".xml", ignoreCase = true) }
                ?.sortedBy { it.name.lowercase(Locale.ROOT) }
                ?.forEach { xmlFile ->
                    val imgFile = resolveImageFromSubsetXml(xmlFile) ?: return@forEach
                    val id = GameLibraryUtils.romBaseName(xmlFile.name)
                        .removePrefix("background-art-")
                        .removePrefix("background-")
                    if (seenIds.add(id.lowercase(Locale.ROOT))) {
                        val label = id.replace('-', ' ').replace('_', ' ')
                            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                        result.add(ThemeBackgroundVariant(id = id, displayName = label, imageUri = imgFile.toURI().toString()))
                    }
                }
        }

        return result
    }

    private fun scanSafThemeDir(context: Context, treeUri: Uri, targetTheme: SafChild): EsDeThemeAssets {
        val logos = mutableMapOf<String, String>()
        val backgrounds = mutableMapOf<String, String>()

        fun scanMediaDir(dirDocId: String, isLogo: Boolean) {
            val allowed = if (isLogo) LOGO_EXTENSIONS else BG_EXTENSIONS
            val target = if (isLogo) logos else backgrounds
            queryChildren(context, treeUri, dirDocId)
                .filter { !it.isDirectory && GameLibraryUtils.fileExtension(it.name) in allowed }
                .forEach { file ->
                    val sys = resolveThemeSystemId(GameLibraryUtils.romBaseName(file.name)) ?: return@forEach
                    if (sys !in target || (isLogo && file.name.endsWith(".svg", ignoreCase = true))) {
                        target[sys] = file.uri.toString()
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

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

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
