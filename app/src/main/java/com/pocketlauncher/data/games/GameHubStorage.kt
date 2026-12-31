package com.pocketlauncher.data.games

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

object GameHubStorage {
    const val DEFAULT_FOLDER_NAME = "PocketHub"
    const val LEGACY_FOLDER_NAME = "GameHub"
    const val MEDIA_ROOT_FOLDER = "downloaded_media"
    const val LEGACY_MEDIA_ROOT_FOLDER = "media"
    const val DELETED_BACKUP_FOLDER = "deleted"
    private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")
    private val VIDEO_EXTENSIONS = setOf("mp4", "webm", "mkv")
    private val MANUAL_EXTENSIONS = setOf("pdf")
    private val JUNK_MEDIA_EXTENSIONS = setOf("json", "xml", "txt", "nfo", "ini", "cfg", "db", "ds_store")
    private val JUNK_MEDIA_FILENAMES = setOf("metadata.txt", "systeminfo.txt", "gamelist.xml", "thumbs.db", ".ds_store")

    const val MEDIA_COVERS = "covers"
    const val MEDIA_BACKCOVERS = "backcovers"
    const val MEDIA_SCREENSHOTS = "screenshots"
    const val MEDIA_FANART = "fanart"
    const val MEDIA_MARQUEES = "marquees"
    const val MEDIA_VIDEOS = "videos"
    const val MEDIA_PHYSICAL = "physicalmedia"
    const val MEDIA_MIXIMAGES = "miximages"
    const val MEDIA_3DBOXES = "3dboxes"
    const val MEDIA_TITLESCREENS = "titlescreens"
    const val MEDIA_MANUALS = "manuals"

    /**
     * Canonical ES-DE system folder name for media/metadata storage (e.g. `androidgames` for
     * [GameSystem.ANDROID], `gba` for GBA, `gc` for GameCube).
     */
    fun systemStorageFolderName(systemId: String): String =
        GameSystem.fromId(systemId)?.esDeFolderName ?: sanitizeFileName(systemId)

    /**
     * Ordered candidate folder names for reading media/metadata for [systemId]:
     * legacy/alias names first, canonical ES-DE folder name last so canonical takes precedence.
     */
    fun systemReadFolderNames(systemId: String): List<String> {
        val canonical = systemStorageFolderName(systemId)
        val raw = sanitizeFileName(systemId)
        return listOf(raw, canonical).distinctBy { it.lowercase(Locale.ROOT) }
    }

    fun resolveDefaultRootDir(baseDir: File): File {
        val preferred = File(baseDir, DEFAULT_FOLDER_NAME)
        val legacy = File(baseDir, LEGACY_FOLDER_NAME)
        if (!preferred.exists() && legacy.isDirectory && (legacy.list()?.isNotEmpty() == true)) {
            return legacy
        }
        return preferred
    }

    fun defaultRootDir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return resolveDefaultRootDir(base).also { if (!it.exists()) it.mkdirs() }
    }

    fun deleteDefaultDataDirs(context: Context) {
        val bases = listOfNotNull(context.getExternalFilesDir(null), context.filesDir).distinct()
        bases.forEach { base ->
            listOf(DEFAULT_FOLDER_NAME, LEGACY_FOLDER_NAME).forEach { folder ->
                runCatching { File(base, folder).deleteRecursively() }
            }
        }
    }

    fun defaultDisplayPath(context: Context): String {
        val abs = defaultRootDir(context).absolutePath
        return formatDisplayPath(abs, null, context)
    }

    private fun resolveVolumeLabel(context: Context?, rawVolume: String): String {
        val isPrimary = rawVolume.equals("primary", ignoreCase = true)
        if (context != null) {
            val sm = runCatching {
                context.getSystemService(Context.STORAGE_SERVICE) as? android.os.storage.StorageManager
            }.getOrNull()
            if (sm != null) {
                val vol = if (isPrimary) {
                    runCatching { sm.primaryStorageVolume }.getOrNull()
                } else {
                    runCatching {
                        sm.storageVolumes.firstOrNull { v ->
                            v.uuid?.equals(rawVolume, ignoreCase = true) == true
                        }
                    }.getOrNull()
                }
                val desc = vol?.let { runCatching { it.getDescription(context) }.getOrNull() }
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                if (desc != null) return desc
            }
        }
        return when {
            isPrimary -> "Internal"
            rawVolume.isNotBlank() -> rawVolume
            else -> ""
        }
    }

    fun formatDisplayPath(
        defaultAbsolutePath: String,
        customTreeUri: String?,
        context: Context? = null
    ): String {
        if (!customTreeUri.isNullOrBlank()) {
            val decoded = runCatching {
                java.net.URLDecoder.decode(customTreeUri, "UTF-8")
            }.getOrDefault(customTreeUri)
            val treePart = decoded.substringAfter("/tree/", decoded).substringBefore("/document/")
            val colonIdx = treePart.indexOf(':')
            if (colonIdx >= 0) {
                val rawVolume = treePart.substring(0, colonIdx).trim('/')
                val relPath = treePart.substring(colonIdx + 1).trim('/')
                val volumeLabel = resolveVolumeLabel(context, rawVolume)
                return when {
                    volumeLabel.isNotBlank() && relPath.isNotBlank() -> "$volumeLabel/$relPath"
                    volumeLabel.isNotBlank() -> "$volumeLabel/"
                    relPath.isNotBlank() -> relPath
                    else -> decoded
                }
            }
            return treePart.ifBlank { decoded }
        }
        val marker = "/Android/data/"
        val idx = defaultAbsolutePath.indexOf(marker)
        return if (idx >= 0) {
            val primaryLabel = resolveVolumeLabel(context, "primary")
            "$primaryLabel/${defaultAbsolutePath.substring(idx + 1)}"
        } else {
            defaultAbsolutePath
        }
    }

    fun resolveMediaRelativePath(systemId: String, mediaType: String, baseName: String, extension: String): String {
        val safeSystem = systemStorageFolderName(systemId)
        val safeBase = sanitizeFileName(baseName)
        val safeExt = extension.trimStart('.').lowercase(Locale.ROOT).ifBlank { "png" }
        return "$MEDIA_ROOT_FOLDER/$safeSystem/$mediaType/$safeBase.$safeExt"
    }

    private val UNSAFE_FILE_CHARS = Regex("""[\\/:*?"<>|]""")
    private val UNSAFE_EXT_CHARS = Regex("""[^a-z0-9]""")

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(UNSAFE_FILE_CHARS, "_").replace("..", "_").trim().trim('.')
        return cleaned.ifBlank { "game" }
    }

    private fun sanitizeExt(raw: String): String =
        raw.trimStart('.').lowercase(Locale.ROOT).replace(UNSAFE_EXT_CHARS, "").ifBlank { "png" }

    private fun isInsideRoot(root: File, target: File): Boolean = runCatching {
        val rootCanonical = root.canonicalPath + File.separator
        target.canonicalPath.startsWith(rootCanonical)
    }.getOrDefault(false)

    fun saveMediaFile(
        context: Context,
        customTreeUri: String?,
        systemId: String,
        mediaType: String,
        baseName: String,
        extension: String,
        sourceFile: File
    ): String? {
        if (!sourceFile.isFile) return null
        val safeSystem = systemStorageFolderName(systemId)
        val safeMediaType = sanitizeFileName(mediaType)
        val safeBase = sanitizeFileName(baseName)
        val safeExt = sanitizeExt(extension)
        val fileName = "$safeBase.$safeExt"
        if (!customTreeUri.isNullOrBlank()) {
            val saved = saveToSafTree(
                context = context,
                treeUri = Uri.parse(customTreeUri),
                segments = listOf(MEDIA_ROOT_FOLDER, safeSystem, safeMediaType),
                fileName = fileName,
                mimeType = mimeForExtension(safeExt),
                writePayload = { out -> sourceFile.inputStream().use { inp -> inp.copyTo(out, 64 * 1024) } }
            )
            if (saved != null) return saved
        }
        return runCatching {
            val root = defaultRootDir(context)
            val dir = File(root, "$MEDIA_ROOT_FOLDER/$safeSystem/$safeMediaType")
            val outFile = File(dir, fileName)
            if (!isInsideRoot(root, outFile)) return@runCatching null
            if (!dir.exists()) dir.mkdirs()
            sourceFile.inputStream().use { inp ->
                outFile.outputStream().use { out -> inp.copyTo(out, 64 * 1024) }
            }
            Uri.fromFile(outFile).toString()
        }.getOrNull()
    }

    fun saveMediaBytes(
        context: Context,
        customTreeUri: String?,
        systemId: String,
        mediaType: String,
        baseName: String,
        extension: String,
        bytes: ByteArray
    ): String? {
        val safeSystem = systemStorageFolderName(systemId)
        val safeMediaType = sanitizeFileName(mediaType)
        val safeBase = sanitizeFileName(baseName)
        val safeExt = sanitizeExt(extension)
        val fileName = "$safeBase.$safeExt"
        if (!customTreeUri.isNullOrBlank()) {
            val saved = saveToSafTree(
                context = context,
                treeUri = Uri.parse(customTreeUri),
                segments = listOf(MEDIA_ROOT_FOLDER, safeSystem, safeMediaType),
                fileName = fileName,
                mimeType = mimeForExtension(safeExt),
                bytes = bytes
            )
            if (saved != null) return saved
        }
        return runCatching {
            val root = defaultRootDir(context)
            val dir = File(root, "$MEDIA_ROOT_FOLDER/$safeSystem/$safeMediaType")
            val out = File(dir, fileName)
            if (!isInsideRoot(root, out)) return@runCatching null
            if (!dir.exists()) dir.mkdirs()
            out.writeBytes(bytes)
            Uri.fromFile(out).toString()
        }.getOrNull()
    }

    fun scanLocalSystemMedia(
        context: Context,
        customTreeUri: String?,
        systemId: String
    ): SystemMediaIndex {
        val defaultIndex = scanFileSystemMedia(defaultRootDir(context), systemId)
        if (customTreeUri.isNullOrBlank()) return defaultIndex
        val safIndex = scanSafSystemMedia(context, Uri.parse(customTreeUri), systemId)
        return defaultIndex.mergeWith(safIndex)
    }

    private fun scanFileSystemMedia(root: File, systemId: String): SystemMediaIndex {
        // Read legacy `media/` first, then canonical ES-DE `downloaded_media/` so canonical wins.
        var combined = SystemMediaIndex()
        val roots = listOf(LEGACY_MEDIA_ROOT_FOLDER, MEDIA_ROOT_FOLDER)
        val sysNames = systemReadFolderNames(systemId)
        for (mediaRootName in roots) {
            for (sysFolder in sysNames) {
                val sysDir = File(root, "$mediaRootName/$sysFolder")
                if (!sysDir.isDirectory) continue
                fun readType(folder: String, extensions: Set<String> = IMAGE_EXTENSIONS): Map<String, String> {
                    val dir = File(sysDir, folder)
                    if (!dir.isDirectory) return emptyMap()
                    return dir.listFiles()
                        ?.filter { it.isFile && GameLibraryUtils.fileExtension(it.name) in extensions }
                        ?.associate {
                            GameLibraryUtils.romBaseName(it.name).lowercase(Locale.ROOT) to Uri.fromFile(it).toString()
                        }
                        ?: emptyMap()
                }
                combined = combined.mergeWith(
                    SystemMediaIndex(
                        covers = readType(MEDIA_COVERS),
                        backcovers = readType(MEDIA_BACKCOVERS),
                        screenshots = readType(MEDIA_SCREENSHOTS),
                        marquees = readType(MEDIA_MARQUEES),
                        fanart = readType(MEDIA_FANART),
                        titlescreens = readType(MEDIA_TITLESCREENS),
                        physicalMedia = readType(MEDIA_PHYSICAL),
                        boxes3d = readType(MEDIA_3DBOXES),
                        miximages = readType(MEDIA_MIXIMAGES),
                        videos = readType(MEDIA_VIDEOS, VIDEO_EXTENSIONS),
                        manuals = readType(MEDIA_MANUALS, MANUAL_EXTENSIONS)
                    )
                )
            }
        }
        return combined
    }

    private fun scanSafSystemMedia(context: Context, treeUri: Uri, systemId: String): SystemMediaIndex {
        var combined = SystemMediaIndex()
        val treeRootId = DocumentsContract.getTreeDocumentId(treeUri)
        val roots = listOf(LEGACY_MEDIA_ROOT_FOLDER, MEDIA_ROOT_FOLDER)
        val sysNames = systemReadFolderNames(systemId)
        for (mediaRootName in roots) {
            val mediaDocId = findChildDir(context, treeUri, treeRootId, mediaRootName) ?: continue
            for (sysFolder in sysNames) {
                val sysDocId = findChildDir(context, treeUri, mediaDocId, sysFolder) ?: continue
                val mediaTypeDirs = queryChildren(context, treeUri, sysDocId).filter { it.isDirectory }
                if (mediaTypeDirs.isEmpty()) continue

                fun readType(folder: String, extensions: Set<String> = IMAGE_EXTENSIONS): Map<String, String> {
                    val dir = mediaTypeDirs.firstOrNull { it.name.equals(folder, ignoreCase = true) } ?: return emptyMap()
                    return queryChildren(context, treeUri, dir.docId)
                        .filter { !it.isDirectory && GameLibraryUtils.fileExtension(it.name) in extensions }
                        .associate { GameLibraryUtils.romBaseName(it.name).lowercase(Locale.ROOT) to it.uri.toString() }
                }
                combined = combined.mergeWith(
                    SystemMediaIndex(
                        covers = readType(MEDIA_COVERS),
                        backcovers = readType(MEDIA_BACKCOVERS),
                        screenshots = readType(MEDIA_SCREENSHOTS),
                        marquees = readType(MEDIA_MARQUEES),
                        fanart = readType(MEDIA_FANART),
                        titlescreens = readType(MEDIA_TITLESCREENS),
                        physicalMedia = readType(MEDIA_PHYSICAL),
                        boxes3d = readType(MEDIA_3DBOXES),
                        miximages = readType(MEDIA_MIXIMAGES),
                        videos = readType(MEDIA_VIDEOS, VIDEO_EXTENSIONS),
                        manuals = readType(MEDIA_MANUALS, MANUAL_EXTENSIONS)
                    )
                )
            }
        }
        return combined
    }

    data class VideoCleanupPlan(
        val localFiles: List<File> = emptyList(),
        val safVideos: List<SafChild> = emptyList()
    ) {
        val totalFiles: Int get() = localFiles.size + safVideos.size
        val totalBytes: Long get() = localFiles.sumOf { it.length().coerceAtLeast(0L) } + safVideos.sumOf { it.sizeBytes }
        val isEmpty: Boolean get() = totalFiles == 0
    }

    /**
     * Scans default storage and optional custom SAF tree for downloaded video previews without deleting anything.
     */
    fun scanDownloadedVideos(
        context: Context,
        customTreeUri: String?,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): VideoCleanupPlan {
        val localFiles = mutableListOf<File>()
        var scanned = 0
        runCatching {
            listOf(LEGACY_MEDIA_ROOT_FOLDER, MEDIA_ROOT_FOLDER).forEach { rootName ->
                val mediaRoot = File(defaultRootDir(context), rootName)
                if (mediaRoot.isDirectory) {
                    mediaRoot.listFiles()?.filter { it.isDirectory }?.forEach { sysDir ->
                        val videoDir = File(sysDir, MEDIA_VIDEOS)
                        if (videoDir.isDirectory) {
                            videoDir.listFiles()?.filter { it.isFile }?.forEach { f ->
                                localFiles += f
                                scanned++
                                if (scanned % 25 == 0) onProgress?.invoke(scanned, 0, f.name)
                            }
                        }
                    }
                }
            }
        }
        val safVideos = mutableListOf<SafChild>()
        if (!customTreeUri.isNullOrBlank()) {
            runCatching {
                val treeUri = Uri.parse(customTreeUri)
                val treeRootId = DocumentsContract.getTreeDocumentId(treeUri)
                listOf(LEGACY_MEDIA_ROOT_FOLDER, MEDIA_ROOT_FOLDER).forEach { rootName ->
                    val mediaDocId = findChildDir(context, treeUri, treeRootId, rootName) ?: return@forEach
                    queryChildren(context, treeUri, mediaDocId).filter { it.isDirectory }.forEach { sysDir ->
                        val videosDocId = findChildDir(context, treeUri, sysDir.docId, MEDIA_VIDEOS) ?: return@forEach
                        queryChildren(context, treeUri, videosDocId).filter { !it.isDirectory }.forEach { child ->
                            safVideos += child
                            scanned++
                            if (scanned % 25 == 0) onProgress?.invoke(scanned, 0, child.name)
                        }
                    }
                }
            }
        }
        return VideoCleanupPlan(localFiles = localFiles, safVideos = safVideos)
    }

    /**
     * Deletes all video files collected in [plan] and returns the number of deleted files.
     */
    fun executeDeleteVideos(
        context: Context,
        plan: VideoCleanupPlan,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): Int {
        val total = plan.totalFiles
        var processed = 0
        var deleted = 0
        plan.localFiles.forEach { f ->
            processed++
            onProgress?.invoke(processed, total, f.name)
            if (runCatching { f.delete() }.getOrDefault(false)) deleted++
            val parent = f.parentFile
            if (parent != null && parent.list()?.isEmpty() == true) runCatching { parent.delete() }
        }
        plan.safVideos.forEach { child ->
            processed++
            onProgress?.invoke(processed, total, child.name)
            if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, child.uri) }.getOrDefault(false)) {
                deleted++
            }
        }
        return deleted
    }

    /**
     * Deletes all downloaded videos in default PocketHub storage (and custom SAF storage if set).
     * Returns the number of deleted video files.
     */
    fun deleteAllVideos(
        context: Context,
        customTreeUri: String?,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): Int {
        val plan = scanDownloadedVideos(context, customTreeUri, onProgress)
        if (plan.isEmpty) return 0
        return executeDeleteVideos(context, plan, onProgress)
    }

    data class OrphanFileItem(
        val file: File,
        val relativePath: String,
        val sizeBytes: Long
    )

    data class OrphanSafItem(
        val treeUri: Uri,
        val parentDocId: String,
        val child: SafChild,
        val relativeSegments: List<String>
    )

    data class OrphanWholeLocalDir(
        val dir: File,
        val relativePath: String,
        val fileCount: Int,
        val dirCount: Int,
        val totalBytes: Long
    )

    data class OrphanWholeSafDir(
        val treeUri: Uri,
        val mediaDocId: String,
        val sysDir: SafChild,
        val mediaFolderName: String,
        val fileCount: Int,
        val dirCount: Int,
        val totalBytes: Long
    )

    data class OrphanMetadataCleanup(
        val systemId: String,
        val removedCount: Int,
        val filteredMetadata: Map<String, LocalGameMetadata>
    )

    data class OrphanCleanupPlan(
        val fileItems: List<OrphanFileItem> = emptyList(),
        val wholeLocalDirs: List<OrphanWholeLocalDir> = emptyList(),
        val emptyDirCount: Int = 0,
        val safItems: List<OrphanSafItem> = emptyList(),
        val wholeSafDirs: List<OrphanWholeSafDir> = emptyList(),
        val safMediaRootIds: List<Pair<Uri, String>> = emptyList(),
        val safEmptyDirCount: Int = 0,
        val metadataCleanups: List<OrphanMetadataCleanup> = emptyList(),
        val customTreeUri: String? = null
    ) {
        val totalFiles: Int
            get() = fileItems.size + safItems.size +
                wholeLocalDirs.sumOf { it.fileCount } + wholeSafDirs.sumOf { it.fileCount }
        val totalMetadataEntries: Int get() = metadataCleanups.sumOf { it.removedCount }
        val totalEmptyDirs: Int
            get() = emptyDirCount + safEmptyDirCount +
                wholeLocalDirs.sumOf { it.dirCount } + wholeSafDirs.sumOf { it.dirCount }
        val totalBytes: Long
            get() = fileItems.sumOf { it.sizeBytes } + safItems.sumOf { it.child.sizeBytes } +
                wholeLocalDirs.sumOf { it.totalBytes } + wholeSafDirs.sumOf { it.totalBytes }
        val isEmpty: Boolean get() = totalFiles == 0 && totalMetadataEntries == 0 && totalEmptyDirs == 0
    }

    data class OrphanCleanupResult(
        val cleanedFiles: Int,
        val prunedDirs: Int,
        val cleanedMetadata: Int,
        val movedToBackup: Boolean
    ) {
        val totalCleaned: Int get() = cleanedFiles + prunedDirs + cleanedMetadata
    }

    internal fun isOrphanedMediaFile(
        fileName: String,
        depthFromSystemDir: Int,
        validKeysForSystem: Set<String>
    ): Boolean {
        val lowerName = fileName.lowercase(Locale.ROOT)
        if (lowerName == ".nomedia") return false
        if (validKeysForSystem.isEmpty()) return true
        if (lowerName in JUNK_MEDIA_FILENAMES) return true
        val ext = lowerName.substringAfterLast('.', "")
        if (ext in JUNK_MEDIA_EXTENSIONS) return true
        // Loose files directly inside <mediaRoot>/<sysDir>/ (depth 1 from system dir) are not PocketLauncher media.
        if (depthFromSystemDir <= 1) return true
        val key = GameLibraryUtils.romBaseName(fileName).lowercase(Locale.ROOT)
        return key !in validKeysForSystem
    }

    /**
     * Scans default storage and optional custom SAF tree for orphaned media files,
     * ES-DE leftover sidecars (json/xml/txt), empty directories, and stale metadata entries
     * without modifying anything on disk.
     */
    fun scanOrphanedMedia(
        context: Context,
        customTreeUri: String?,
        validBaseKeysBySystem: Map<String, Set<String>>,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): OrphanCleanupPlan {
        val expandedValidKeys = buildMap<String, Set<String>> {
            validBaseKeysBySystem.forEach { (sysId, keys) ->
                put(sysId.lowercase(Locale.ROOT), keys)
                put(systemStorageFolderName(sysId).lowercase(Locale.ROOT), keys)
            }
        }
        val fileItems = mutableListOf<OrphanFileItem>()
        val wholeLocalDirs = mutableListOf<OrphanWholeLocalDir>()
        var localEmptyDirs = 0
        val metadataCleanups = mutableListOf<OrphanMetadataCleanup>()

        // 1. Default file system storage
        runCatching {
            val root = defaultRootDir(context)
            listOf(LEGACY_MEDIA_ROOT_FOLDER, MEDIA_ROOT_FOLDER).forEach { folderName ->
                val mediaRoot = File(root, folderName)
                if (mediaRoot.isDirectory) {
                    mediaRoot.listFiles()?.filter { it.isDirectory }?.forEach { sysDir ->
                        val sysNameLower = sysDir.name.lowercase(Locale.ROOT)
                        val validKeys = expandedValidKeys[sysNameLower].orEmpty()
                        if (validKeys.isEmpty()) {
                            var fCount = 0
                            var dCount = 1
                            var bytes = 0L
                            fun countAll(dir: File) {
                                dir.listFiles()?.forEach { child ->
                                    if (child.isDirectory) {
                                        dCount++
                                        countAll(child)
                                    } else if (child.isFile) {
                                        fCount++
                                        bytes += child.length().coerceAtLeast(0L)
                                    }
                                }
                            }
                            countAll(sysDir)
                            wholeLocalDirs += OrphanWholeLocalDir(
                                dir = sysDir,
                                relativePath = "$folderName/${sysDir.name}",
                                fileCount = fCount,
                                dirCount = dCount,
                                totalBytes = bytes
                            )
                        } else {
                            val (items, emptyDirs) = scanSingleLocalSystemDir(sysDir, "$folderName/${sysDir.name}", validKeys, onProgress)
                            fileItems += items
                            localEmptyDirs += emptyDirs
                        }
                    }
                }
            }
            val metaRoot = File(root, "metadata")
            if (metaRoot.isDirectory) {
                metaRoot.listFiles()?.filter { it.isDirectory }?.forEach { sysDir ->
                    val sysId = sysDir.name
                    val validKeys = validBaseKeysBySystem[sysId]
                    val existing = readSystemMetadata(context, null, sysId)
                    if (existing.isNotEmpty()) {
                        val filtered = if (validKeys.isNullOrEmpty()) emptyMap()
                        else existing.filterKeys { k -> k in validKeys }
                        val removed = existing.size - filtered.size
                        if (removed > 0) {
                            metadataCleanups += OrphanMetadataCleanup(sysId, removed, filtered)
                        }
                    }
                }
            }
        }

        // 2. Custom SAF data tree if configured
        val safItems = mutableListOf<OrphanSafItem>()
        val wholeSafDirs = mutableListOf<OrphanWholeSafDir>()
        val safMediaRootIds = mutableListOf<Pair<Uri, String>>()
        var safEmptyDirs = 0
        if (!customTreeUri.isNullOrBlank()) {
            runCatching {
                val treeUri = Uri.parse(customTreeUri)
                val treeRootId = DocumentsContract.getTreeDocumentId(treeUri)
                var scannedCount = 0
                listOf(LEGACY_MEDIA_ROOT_FOLDER, MEDIA_ROOT_FOLDER).forEach { mediaFolderName ->
                    val mediaDocId = findChildDir(context, treeUri, treeRootId, mediaFolderName) ?: return@forEach
                    safMediaRootIds += treeUri to mediaDocId
                    val sysDirs = queryChildren(context, treeUri, mediaDocId).filter { it.isDirectory }
                    sysDirs.forEach { sysDir ->
                        val sysNameLower = sysDir.name.lowercase(Locale.ROOT)
                        val validKeys = expandedValidKeys[sysNameLower].orEmpty()
                        if (validKeys.isEmpty()) {
                            var fCount = 0
                            var dCount = 1
                            var bytes = 0L
                            fun countSafAll(parentDocId: String) {
                                val children = queryChildrenStrict(context, treeUri, parentDocId) ?: return
                                children.forEach { child ->
                                    if (child.isDirectory) {
                                        dCount++
                                        countSafAll(child.docId)
                                    } else {
                                        fCount++
                                        bytes += child.sizeBytes
                                        scannedCount++
                                        if (scannedCount % 25 == 0) {
                                            onProgress?.invoke(scannedCount, 0, child.name)
                                        }
                                    }
                                }
                            }
                            countSafAll(sysDir.docId)
                            wholeSafDirs += OrphanWholeSafDir(
                                treeUri = treeUri,
                                mediaDocId = mediaDocId,
                                sysDir = sysDir,
                                mediaFolderName = mediaFolderName,
                                fileCount = fCount,
                                dirCount = dCount,
                                totalBytes = bytes
                            )
                        } else {
                            fun walkSafDir(parentDocId: String, depth: Int, relSegments: List<String>): Boolean {
                                val children = queryChildrenStrict(context, treeUri, parentDocId) ?: return true
                                var hasKeptContent = false
                                children.forEach { child ->
                                    if (child.isDirectory) {
                                        val subHasKept = walkSafDir(child.docId, depth + 1, relSegments + child.name)
                                        if (subHasKept) {
                                            hasKeptContent = true
                                        } else {
                                            safEmptyDirs++
                                        }
                                    } else {
                                        scannedCount++
                                        if (scannedCount % 25 == 0) {
                                            onProgress?.invoke(scannedCount, 0, child.name)
                                        }
                                        if (isOrphanedMediaFile(child.name, depth, validKeys)) {
                                            safItems += OrphanSafItem(
                                                treeUri = treeUri,
                                                parentDocId = parentDocId,
                                                child = child,
                                                relativeSegments = relSegments
                                            )
                                        } else {
                                            hasKeptContent = true
                                        }
                                    }
                                }
                                return hasKeptContent
                            }
                            val sysHasKept = walkSafDir(sysDir.docId, 1, listOf(mediaFolderName, sysDir.name))
                            if (!sysHasKept) {
                                safEmptyDirs++
                            }
                        }
                    }
                }
            }
        }

        return OrphanCleanupPlan(
            fileItems = fileItems,
            wholeLocalDirs = wholeLocalDirs,
            emptyDirCount = localEmptyDirs,
            safItems = safItems,
            wholeSafDirs = wholeSafDirs,
            safMediaRootIds = safMediaRootIds,
            safEmptyDirCount = safEmptyDirs,
            metadataCleanups = metadataCleanups,
            customTreeUri = customTreeUri
        )
    }

    /**
     * Executes a previously scanned [OrphanCleanupPlan].
     * Always wipes any previous `deleted/` backup folder first, then either deletes orphaned files
     * directly or moves them into `deleted/` for safekeeping until the next cleanup run.
     */
    fun executeOrphanCleanup(
        context: Context,
        plan: OrphanCleanupPlan,
        backupToDeletedFolder: Boolean,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): OrphanCleanupResult {
        val defaultRoot = defaultRootDir(context)
        // Always wipe previous backup folder on every cleanup pass
        runCatching {
            val prevLocalDeleted = File(defaultRoot, DELETED_BACKUP_FOLDER)
            if (prevLocalDeleted.exists()) prevLocalDeleted.deleteRecursively()
        }
        if (!plan.customTreeUri.isNullOrBlank()) {
            runCatching {
                val treeUri = Uri.parse(plan.customTreeUri)
                val treeRootId = DocumentsContract.getTreeDocumentId(treeUri)
                val prevSafDeleted = findChildDir(context, treeUri, treeRootId, DELETED_BACKUP_FOLDER)
                if (prevSafDeleted != null) {
                    val prevUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, prevSafDeleted)
                    DocumentsContract.deleteDocument(context.contentResolver, prevUri)
                    evictSafDirCache(treeUri)
                }
            }
        }

        val totalWork = plan.fileItems.size + plan.safItems.size + plan.wholeLocalDirs.size + plan.wholeSafDirs.size
        var processed = 0
        var cleanedFiles = 0
        var prunedDirs = 0

        // 1a. Whole unused local system directories (fast single rename or recursive delete)
        val localBackupRoot = File(defaultRoot, DELETED_BACKUP_FOLDER)
        plan.wholeLocalDirs.forEach { item ->
            processed++
            onProgress?.invoke(processed, totalWork, item.dir.name)
            val ok = if (backupToDeletedFolder) {
                moveLocalDirToBackup(item.dir, File(localBackupRoot, item.relativePath))
            } else {
                item.dir.deleteRecursively()
            }
            if (ok) {
                cleanedFiles += item.fileCount
                prunedDirs += item.dirCount
            }
        }

        // 1b. Individual local file items
        plan.fileItems.forEach { item ->
            processed++
            onProgress?.invoke(processed, totalWork, item.file.name)
            val ok = if (backupToDeletedFolder) {
                moveLocalFileToBackup(item.file, File(localBackupRoot, item.relativePath))
            } else {
                item.file.delete()
            }
            if (ok) cleanedFiles++
        }

        // 2a. Whole unused SAF system directories (single deleteDocument or moveDocument per system!)
        plan.wholeSafDirs.forEach { item ->
            processed++
            onProgress?.invoke(processed, totalWork, item.sysDir.name)
            val ok = if (backupToDeletedFolder) {
                moveSafDirToBackup(context, item)
            } else {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, item.sysDir.uri) }.getOrDefault(false)
            }
            if (ok) {
                cleanedFiles += item.fileCount
                prunedDirs += item.dirCount
            }
        }

        // 2b. Individual SAF items
        plan.safItems.forEach { item ->
            processed++
            onProgress?.invoke(processed, totalWork, item.child.name)
            val ok = if (backupToDeletedFolder) {
                moveSafFileToBackup(context, item)
            } else {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, item.child.uri) }.getOrDefault(false)
            }
            if (ok) cleanedFiles++
        }

        // 3. Metadata cleanups
        var cleanedMetadata = 0
        plan.metadataCleanups.forEach { mc ->
            runCatching {
                writeSystemMetadata(context, null, mc.systemId, mc.filteredMetadata)
                cleanedMetadata += mc.removedCount
            }
        }

        // 4. Prune remaining empty directories bottom-up on local storage and SAF
        runCatching {
            listOf(LEGACY_MEDIA_ROOT_FOLDER, MEDIA_ROOT_FOLDER).forEach { folderName ->
                prunedDirs += pruneEmptyDirsBottomUp(File(defaultRoot, folderName))
            }
        }
        plan.safMediaRootIds.forEach { (treeUri, mediaDocId) ->
            runCatching {
                prunedDirs += pruneEmptySafDirsBottomUp(context, treeUri, mediaDocId)
                prunedDirs += pruneEmptyDuplicateSafDirs(context, treeUri, mediaDocId)
                evictSafDirCache(treeUri)
            }
        }

        return OrphanCleanupResult(
            cleanedFiles = cleanedFiles,
            prunedDirs = prunedDirs,
            cleanedMetadata = cleanedMetadata,
            movedToBackup = backupToDeletedFolder
        )
    }

    private fun moveLocalDirToBackup(srcDir: File, destDir: File): Boolean = runCatching {
        destDir.parentFile?.mkdirs()
        if (destDir.exists()) destDir.deleteRecursively()
        if (srcDir.renameTo(destDir)) return@runCatching true
        srcDir.copyRecursively(destDir, overwrite = true) && srcDir.deleteRecursively()
    }.getOrDefault(false)

    private fun moveSafDirToBackup(context: Context, item: OrphanWholeSafDir): Boolean = runCatching {
        val treeRootId = DocumentsContract.getTreeDocumentId(item.treeUri)
        val deletedRootId = findOrCreateChildDir(context, item.treeUri, treeRootId, DELETED_BACKUP_FOLDER)
            ?: return@runCatching false
        val targetMediaDocId = findOrCreateChildDir(context, item.treeUri, deletedRootId, item.mediaFolderName)
            ?: return@runCatching false
        val sourceParentUri = DocumentsContract.buildDocumentUriUsingTree(item.treeUri, item.mediaDocId)
        val targetParentUri = DocumentsContract.buildDocumentUriUsingTree(item.treeUri, targetMediaDocId)
        val moved = runCatching {
            DocumentsContract.moveDocument(context.contentResolver, item.sysDir.uri, sourceParentUri, targetParentUri)
        }.getOrNull()
        if (moved != null) return@runCatching true
        // Fallback: delete whole dir if provider cannot move directories
        DocumentsContract.deleteDocument(context.contentResolver, item.sysDir.uri)
    }.getOrDefault(false)

    private fun scanSingleLocalSystemDir(
        sysDir: File,
        relPrefix: String,
        validKeys: Set<String>,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)?
    ): Pair<List<OrphanFileItem>, Int> {
        val orphanFiles = mutableListOf<OrphanFileItem>()
        var emptyDirCount = 0
        var scannedCount = 0
        fun walk(dir: File, depth: Int, prefix: String): Boolean {
            val children = dir.listFiles() ?: return true
            var hasKeptContent = false
            children.forEach { child ->
                if (child.isDirectory) {
                    val subHasKept = walk(child, depth + 1, "$prefix/${child.name}")
                    if (subHasKept) hasKeptContent = true else emptyDirCount++
                } else if (child.isFile) {
                    scannedCount++
                    if (scannedCount % 25 == 0) onProgress?.invoke(scannedCount, 0, child.name)
                    if (isOrphanedMediaFile(child.name, depth, validKeys)) {
                        orphanFiles += OrphanFileItem(
                            file = child,
                            relativePath = "$prefix/${child.name}",
                            sizeBytes = child.length().coerceAtLeast(0L)
                        )
                    } else {
                        hasKeptContent = true
                    }
                }
            }
            return hasKeptContent
        }
        val sysHasKept = walk(sysDir, 1, relPrefix)
        if (!sysHasKept) emptyDirCount++
        return orphanFiles to emptyDirCount
    }

    private fun moveLocalFileToBackup(src: File, dest: File): Boolean = runCatching {
        dest.parentFile?.mkdirs()
        if (dest.exists()) dest.delete()
        if (src.renameTo(dest)) return@runCatching true
        src.inputStream().use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        src.delete()
    }.getOrDefault(false)

    private fun moveSafFileToBackup(context: Context, item: OrphanSafItem): Boolean = runCatching {
        val treeRootId = DocumentsContract.getTreeDocumentId(item.treeUri)
        var targetParentDocId = findOrCreateChildDir(context, item.treeUri, treeRootId, DELETED_BACKUP_FOLDER)
            ?: return@runCatching false
        for (segment in item.relativeSegments) {
            targetParentDocId = findOrCreateChildDir(context, item.treeUri, targetParentDocId, segment)
                ?: return@runCatching false
        }
        val sourceParentUri = DocumentsContract.buildDocumentUriUsingTree(item.treeUri, item.parentDocId)
        val targetParentUri = DocumentsContract.buildDocumentUriUsingTree(item.treeUri, targetParentDocId)
        val moved = runCatching {
            DocumentsContract.moveDocument(context.contentResolver, item.child.uri, sourceParentUri, targetParentUri)
        }.getOrNull()
        if (moved != null) return@runCatching true
        // Fallback: copy + delete if provider doesn't support moveDocument
        val ext = item.child.name.substringAfterLast('.', "")
        val created = DocumentsContract.createDocument(
            context.contentResolver,
            targetParentUri,
            mimeForExtension(ext),
            item.child.name
        ) ?: return@runCatching false
        val copied = runCatching {
            context.contentResolver.openInputStream(item.child.uri)?.use { input ->
                context.contentResolver.openOutputStream(created, "wt")?.use { output ->
                    input.copyTo(output)
                }
            } != null
        }.getOrDefault(false)
        if (copied) {
            DocumentsContract.deleteDocument(context.contentResolver, item.child.uri)
        } else {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, created) }
            false
        }
    }.getOrDefault(false)

    internal fun pruneEmptyDirsBottomUp(mediaRoot: File): Int {
        if (!mediaRoot.isDirectory) return 0
        var pruned = 0
        fun walk(dir: File, isRoot: Boolean): Boolean {
            val children = dir.listFiles() ?: return false
            var hasRemaining = false
            children.forEach { child ->
                if (child.isDirectory) {
                    if (walk(child, isRoot = false)) {
                        hasRemaining = true
                    }
                } else {
                    hasRemaining = true
                }
            }
            if (!isRoot && !hasRemaining) {
                if (dir.delete()) {
                    pruned++
                    return false
                }
            }
            return hasRemaining || isRoot
        }
        walk(mediaRoot, isRoot = true)
        return pruned
    }

    private fun pruneEmptySafDirsBottomUp(context: Context, treeUri: Uri, mediaDocId: String): Int {
        var pruned = 0
        fun walk(docId: String, docUri: Uri?, isRoot: Boolean): Boolean {
            val children = queryChildrenStrict(context, treeUri, docId) ?: return true
            var hasRemaining = false
            children.forEach { child ->
                if (child.isDirectory) {
                    if (walk(child.docId, child.uri, isRoot = false)) {
                        hasRemaining = true
                    }
                } else {
                    hasRemaining = true
                }
            }
            if (!isRoot && !hasRemaining && docUri != null) {
                if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }.getOrDefault(false)) {
                    pruned++
                    return false
                }
            }
            return hasRemaining || isRoot
        }
        walk(mediaDocId, null, isRoot = true)
        return pruned
    }

    /**
     * Deletes media files and metadata entries belonging to ROMs that no longer exist on disk.
     * [validBaseKeysBySystem] maps systemId -> set of lowercase ROM base names (raw and sanitized).
     */
    fun cleanOrphanedMedia(
        context: Context,
        customTreeUri: String?,
        validBaseKeysBySystem: Map<String, Set<String>>,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): Int {
        val plan = scanOrphanedMedia(context, customTreeUri, validBaseKeysBySystem, onProgress)
        if (plan.isEmpty) return 0
        return executeOrphanCleanup(context, plan, backupToDeletedFolder = false, onProgress = onProgress).totalCleaned
    }

    internal fun scanOrphanedMediaInDir(
        mediaRoot: File,
        mediaFolderName: String,
        validBaseKeysBySystem: Map<String, Set<String>>,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): Pair<List<OrphanFileItem>, Int> {
        if (!mediaRoot.isDirectory) return emptyList<OrphanFileItem>() to 0
        val orphanFiles = mutableListOf<OrphanFileItem>()
        var emptyDirCount = 0
        var scannedCount = 0
        mediaRoot.listFiles()?.filter { it.isDirectory }?.forEach { sysDir ->
            val sysNameLower = sysDir.name.lowercase(Locale.ROOT)
            val validKeys = validBaseKeysBySystem[sysNameLower]
                ?: validBaseKeysBySystem[sysDir.name]
                ?: emptySet()
            fun walk(dir: File, depth: Int, relPrefix: String): Boolean {
                val children = dir.listFiles() ?: return true
                var hasKeptContent = false
                children.forEach { child ->
                    if (child.isDirectory) {
                        val subHasKept = walk(child, depth + 1, "$relPrefix/${child.name}")
                        if (subHasKept) {
                            hasKeptContent = true
                        } else {
                            emptyDirCount++
                        }
                    } else if (child.isFile) {
                        scannedCount++
                        if (scannedCount % 25 == 0) {
                            onProgress?.invoke(scannedCount, 0, child.name)
                        }
                        if (isOrphanedMediaFile(child.name, depth, validKeys)) {
                            orphanFiles += OrphanFileItem(
                                file = child,
                                relativePath = "$relPrefix/${child.name}",
                                sizeBytes = child.length().coerceAtLeast(0L)
                            )
                        } else {
                            hasKeptContent = true
                        }
                    }
                }
                return hasKeptContent
            }
            val sysHasKept = walk(sysDir, 1, "$mediaFolderName/${sysDir.name}")
            if (!sysHasKept) {
                emptyDirCount++
            }
        }
        return orphanFiles to emptyDirCount
    }

    internal fun cleanOrphanedMediaInDir(
        mediaRoot: File,
        validBaseKeysBySystem: Map<String, Set<String>>,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): Int {
        val (orphans, _) = scanOrphanedMediaInDir(mediaRoot, mediaRoot.name, validBaseKeysBySystem, onProgress)
        val total = orphans.size
        var deleted = 0
        orphans.forEachIndexed { idx, item ->
            onProgress?.invoke(idx + 1, total, item.file.name)
            if (item.file.delete()) {
                deleted++
            }
        }
        pruneEmptyDirsBottomUp(mediaRoot)
        return deleted
    }

    fun readSystemMetadata(
        context: Context,
        customTreeUri: String?,
        systemId: String
    ): Map<String, LocalGameMetadata> {
        val raw = readTextFile(context, customTreeUri, listOf("metadata", systemId), "gamelist.json")
            ?: return emptyMap()
        return parseMetadataJson(raw)
    }

    fun writeSystemMetadata(
        context: Context,
        customTreeUri: String?,
        systemId: String,
        metadata: Map<String, LocalGameMetadata>
    ) {
        val json = serializeMetadataJson(metadata)
        writeTextFile(context, customTreeUri, listOf("metadata", systemId), "gamelist.json", json)
    }

    fun readCacheJson(context: Context, customTreeUri: String?, fileName: String): String? =
        readTextFile(context, customTreeUri, listOf("cache"), fileName)

    fun writeCacheJson(context: Context, customTreeUri: String?, fileName: String, content: String) {
        writeTextFile(context, customTreeUri, listOf("cache"), fileName, content)
    }

    fun parseMetadataJson(raw: String): Map<String, LocalGameMetadata> {
        val out = mutableMapOf<String, LocalGameMetadata>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("baseKey").lowercase(Locale.ROOT).takeIf { it.isNotBlank() } ?: continue
                out[key] = LocalGameMetadata(
                    baseKey = key,
                    name = obj.optString("name").takeIf { it.isNotBlank() },
                    description = obj.optString("description").takeIf { it.isNotBlank() },
                    developer = obj.optString("developer").takeIf { it.isNotBlank() },
                    publisher = obj.optString("publisher").takeIf { it.isNotBlank() },
                    genre = obj.optString("genre").takeIf { it.isNotBlank() },
                    releaseYear = obj.optString("releaseYear").takeIf { it.isNotBlank() },
                    players = obj.optString("players").takeIf { it.isNotBlank() },
                    rating = if (obj.has("rating") && !obj.isNull("rating")) obj.optDouble("rating").toFloat() else null,
                    isFavorite = obj.optBoolean("isFavorite", false),
                    playCount = obj.optInt("playCount", 0),
                    lastPlayedMs = obj.optLong("lastPlayedMs", 0L),
                    useFileNameAsTitle = if (obj.has("useFileNameAsTitle") && !obj.isNull("useFileNameAsTitle")) obj.optBoolean("useFileNameAsTitle") else null,
                    manualBeaten = if (obj.has("manualBeaten") && !obj.isNull("manualBeaten")) obj.optBoolean("manualBeaten") else null
                )
            }
        }
        return out
    }

    fun serializeMetadataJson(metadata: Map<String, LocalGameMetadata>): String {
        val arr = JSONArray()
        metadata.values.forEach { m ->
            arr.put(JSONObject().apply {
                put("baseKey", m.baseKey)
                if (m.name != null) put("name", m.name)
                if (m.description != null) put("description", m.description)
                if (m.developer != null) put("developer", m.developer)
                if (m.publisher != null) put("publisher", m.publisher)
                if (m.genre != null) put("genre", m.genre)
                if (m.releaseYear != null) put("releaseYear", m.releaseYear)
                if (m.players != null) put("players", m.players)
                if (m.rating != null) put("rating", m.rating.toDouble())
                put("isFavorite", m.isFavorite)
                put("playCount", m.playCount)
                put("lastPlayedMs", m.lastPlayedMs)
                if (m.useFileNameAsTitle != null) put("useFileNameAsTitle", m.useFileNameAsTitle)
                if (m.manualBeaten != null) put("manualBeaten", m.manualBeaten)
            })
        }
        return arr.toString()
    }

    private fun readTextFile(
        context: Context,
        customTreeUri: String?,
        segments: List<String>,
        fileName: String
    ): String? {
        if (!customTreeUri.isNullOrBlank()) {
            val fromSaf = readFromSafTree(context, Uri.parse(customTreeUri), segments, fileName)
            if (fromSaf != null) return fromSaf
        }
        val root = defaultRootDir(context)
        val file = File(root, (segments + fileName).joinToString("/"))
        if (!isInsideRoot(root, file)) return null
        return if (file.isFile) runCatching { file.readText() }.getOrNull() else null
    }

    private fun writeTextFile(
        context: Context,
        customTreeUri: String?,
        segments: List<String>,
        fileName: String,
        content: String
    ) {
        val bytes = content.toByteArray(Charsets.UTF_8)
        if (!customTreeUri.isNullOrBlank()) {
            val saved = saveToSafTree(context, Uri.parse(customTreeUri), segments, fileName, "application/json", bytes)
            if (saved != null) return
        }
        runCatching {
            val root = defaultRootDir(context)
            val dir = File(root, segments.joinToString("/"))
            val out = File(dir, fileName)
            if (!isInsideRoot(root, out)) return@runCatching
            if (!dir.exists()) dir.mkdirs()
            out.writeBytes(bytes)
        }
    }

    private fun saveToSafTree(
        context: Context,
        treeUri: Uri,
        segments: List<String>,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        allowRetryOnStaleCache: Boolean = true
    ): String? = saveToSafTree(
        context = context,
        treeUri = treeUri,
        segments = segments,
        fileName = fileName,
        mimeType = mimeType,
        writePayload = { out -> out.write(bytes) },
        allowRetryOnStaleCache = allowRetryOnStaleCache
    )

    private fun saveToSafTree(
        context: Context,
        treeUri: Uri,
        segments: List<String>,
        fileName: String,
        mimeType: String,
        writePayload: (java.io.OutputStream) -> Unit,
        allowRetryOnStaleCache: Boolean = true
    ): String? {
        val result = runCatching {
            var currentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            for (segment in segments) {
                currentDocId = findOrCreateChildDir(context, treeUri, currentDocId, segment) ?: return null
            }
            val dirCacheKey = "$treeUri|$currentDocId"
            val nameLower = fileName.lowercase(Locale.ROOT)
            val targetUri = synchronized(safDirLock) {
                val cachedFiles = safFileUriCache[dirCacheKey] ?: run {
                    val children = queryChildrenStrict(context, treeUri, currentDocId)
                        ?: run {
                            Thread.sleep(40L)
                            queryChildrenStrict(context, treeUri, currentDocId)
                        }
                        ?: return@synchronized null
                    HashMap<String, Uri>(children.size).also { map ->
                        children.forEach { child ->
                            if (!child.isDirectory) {
                                map[child.name.lowercase(Locale.ROOT)] = child.uri
                            }
                        }
                        safFileUriCache[dirCacheKey] = map
                    }
                }
                cachedFiles[nameLower] ?: DocumentsContract.createDocument(
                    context.contentResolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDocId),
                    mimeType,
                    fileName
                )?.also { createdUri ->
                    cachedFiles[nameLower] = createdUri
                }
            } ?: return null
            context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                writePayload(out)
            } ?: return null
            targetUri.toString()
        }.getOrNull()
        if (result == null && allowRetryOnStaleCache) {
            evictSafDirCache(treeUri)
            return saveToSafTree(context, treeUri, segments, fileName, mimeType, writePayload, allowRetryOnStaleCache = false)
        }
        return result
    }

    private fun readFromSafTree(
        context: Context,
        treeUri: Uri,
        segments: List<String>,
        fileName: String
    ): String? = runCatching {
        var currentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        for (segment in segments) {
            currentDocId = findChildDir(context, treeUri, currentDocId, segment) ?: return null
        }
        val fileDoc = queryChildren(context, treeUri, currentDocId)
            .firstOrNull { !it.isDirectory && it.name.equals(fileName, ignoreCase = true) }
            ?: return null
        context.contentResolver.openInputStream(fileDoc.uri)?.bufferedReader()?.use { it.readText() }
    }.getOrNull()

    data class SafChild(
        val docId: String,
        val name: String,
        val isDirectory: Boolean,
        val uri: Uri,
        val sizeBytes: Long = 0L
    )

    private fun queryChildren(context: Context, treeUri: Uri, parentDocId: String): List<SafChild> =
        queryChildrenStrict(context, treeUri, parentDocId).orEmpty()

    /**
     * Queries direct children of [parentDocId]. Returns `null` (instead of an empty list) if the
     * ContentResolver query failed or returned a null cursor, so callers never mistake a transient
     * SAF error for a missing directory and create duplicate `"foo (1)"` folders.
     */
    private fun queryChildrenStrict(context: Context, treeUri: Uri, parentDocId: String): List<SafChild>? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )
        return runCatching {
            val cursor = context.contentResolver.query(childrenUri, projection, null, null, null)
                ?: return@runCatching null
            cursor.use { c ->
                val result = mutableListOf<SafChild>()
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                if (idIdx < 0 || nameIdx < 0) return@use null
                while (c.moveToNext()) {
                    val docId = c.getString(idIdx) ?: continue
                    val name = c.getString(nameIdx) ?: continue
                    val mime = if (mimeIdx >= 0) c.getString(mimeIdx) ?: "" else ""
                    val size = if (sizeIdx >= 0 && !c.isNull(sizeIdx)) c.getLong(sizeIdx).coerceAtLeast(0L) else 0L
                    result.add(
                        SafChild(
                            docId = docId,
                            name = name,
                            isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                            uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId),
                            sizeBytes = size
                        )
                    )
                }
                result
            }
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, docUri: Uri): String? = runCatching {
        context.contentResolver.query(
            docUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()

    private fun findChildDir(context: Context, treeUri: Uri, parentDocId: String, name: String): String? =
        queryChildren(context, treeUri, parentDocId)
            .firstOrNull { it.isDirectory && it.name.equals(name, ignoreCase = true) }
            ?.docId

    private val safDirLock = Any()
    private val safDirDocIdCache = HashMap<String, String>()
    private val safFileUriCache = HashMap<String, HashMap<String, Uri>>()
    private val DUPLICATE_DIR_REGEX = Regex("""^(.+?)\s*\(\d+\)$""")

    internal fun isAutoRenamedDuplicateDir(dirName: String, siblingDirNamesLower: Set<String>): Boolean {
        val match = DUPLICATE_DIR_REGEX.matchEntire(dirName.trim()) ?: return false
        val base = match.groupValues[1].trim().lowercase(Locale.ROOT)
        return base.isNotEmpty() && base in siblingDirNamesLower
    }

    private fun evictSafDirCache(treeUri: Uri) {
        val prefix = "$treeUri|"
        synchronized(safDirLock) {
            safDirDocIdCache.keys.removeAll { it.startsWith(prefix) }
            safFileUriCache.keys.removeAll { it.startsWith(prefix) }
        }
    }

    private fun pruneEmptyDuplicateSafDirs(context: Context, treeUri: Uri, parentDocId: String): Int {
        val children = queryChildrenStrict(context, treeUri, parentDocId) ?: return 0
        val dirs = children.filter { it.isDirectory }
        val namesLower = dirs.map { it.name.lowercase(Locale.ROOT) }.toSet()
        var deleted = 0
        dirs.forEach { dir ->
            deleted += pruneEmptyDuplicateSafDirs(context, treeUri, dir.docId)
            if (isAutoRenamedDuplicateDir(dir.name, namesLower)) {
                val sub = queryChildrenStrict(context, treeUri, dir.docId)
                if (sub != null && sub.isEmpty()) {
                    if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, dir.uri) }.getOrDefault(false)) {
                        deleted++
                    }
                }
            }
        }
        return deleted
    }

    fun deleteMediaFile(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            val uri = Uri.parse(uriString)
            when (uri.scheme) {
                "file" -> uri.path?.let { File(it).delete() } ?: false
                "content" -> DocumentsContract.deleteDocument(context.contentResolver, uri)
                else -> false
            }
        }.getOrDefault(false)
    }

    private fun findOrCreateChildDir(context: Context, treeUri: Uri, parentDocId: String, name: String): String? =
        synchronized(safDirLock) {
            val cacheKey = "$treeUri|$parentDocId|${name.lowercase(Locale.ROOT)}"
            safDirDocIdCache[cacheKey]?.let { return@synchronized it }

            val children = queryChildrenStrict(context, treeUri, parentDocId)
                ?: run {
                    Thread.sleep(40L)
                    queryChildrenStrict(context, treeUri, parentDocId)
                }
                ?: return@synchronized null

            children.firstOrNull { it.isDirectory && it.name.equals(name, ignoreCase = true) }?.let { existing ->
                safDirDocIdCache[cacheKey] = existing.docId
                return@synchronized existing.docId
            }

            val created = runCatching {
                DocumentsContract.createDocument(
                    context.contentResolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId),
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    name
                )
            }.getOrNull() ?: return@synchronized findChildDir(context, treeUri, parentDocId, name)?.also {
                safDirDocIdCache[cacheKey] = it
            }

            // Guard against SAF ExternalStorageProvider auto-renaming to "name (1)" if the folder
            // already existed on disk or was created concurrently.
            val actualName = queryDisplayName(context, created)
            if (actualName != null && !actualName.equals(name, ignoreCase = true)) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, created) }
                val existingDocId = findChildDir(context, treeUri, parentDocId, name)
                if (existingDocId != null) {
                    safDirDocIdCache[cacheKey] = existingDocId
                    return@synchronized existingDocId
                }
                return@synchronized null
            }

            val docId = runCatching { DocumentsContract.getDocumentId(created) }.getOrNull()
            if (docId != null) {
                safDirDocIdCache[cacheKey] = docId
            }
            docId
        }

    private fun mimeForExtension(ext: String): String = when (ext.lowercase(Locale.ROOT)) {
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "pdf" -> "application/pdf"
        else -> "image/png"
    }
}
