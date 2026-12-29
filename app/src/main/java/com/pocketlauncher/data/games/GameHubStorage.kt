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
    private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")
    private val VIDEO_EXTENSIONS = setOf("mp4", "webm", "mkv")

    const val MEDIA_COVERS = "covers"
    const val MEDIA_SCREENSHOTS = "screenshots"
    const val MEDIA_FANART = "fanart"
    const val MEDIA_MARQUEES = "marquees"
    const val MEDIA_VIDEOS = "videos"
    const val MEDIA_PHYSICAL = "physicalmedia"
    const val MEDIA_MIXIMAGES = "miximages"
    const val MEDIA_3DBOXES = "3dboxes"
    const val MEDIA_TITLESCREENS = "titlescreens"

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
        return formatDisplayPath(abs, null)
    }

    fun formatDisplayPath(defaultAbsolutePath: String, customTreeUri: String?): String {
        if (!customTreeUri.isNullOrBlank()) {
            val decoded = runCatching {
                java.net.URLDecoder.decode(customTreeUri, "UTF-8")
            }.getOrDefault(customTreeUri)
            val afterColon = decoded.substringAfterLast(':', decoded)
            return afterColon.ifBlank { decoded }
        }
        val marker = "/Android/data/"
        val idx = defaultAbsolutePath.indexOf(marker)
        return if (idx >= 0) {
            defaultAbsolutePath.substring(idx + 1)
        } else {
            defaultAbsolutePath
        }
    }

    fun resolveMediaRelativePath(systemId: String, mediaType: String, baseName: String, extension: String): String {
        val safeBase = sanitizeFileName(baseName)
        val safeExt = extension.trimStart('.').lowercase(Locale.ROOT).ifBlank { "png" }
        return "media/$systemId/$mediaType/$safeBase.$safeExt"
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

    fun saveMediaBytes(
        context: Context,
        customTreeUri: String?,
        systemId: String,
        mediaType: String,
        baseName: String,
        extension: String,
        bytes: ByteArray
    ): String? {
        val safeSystem = sanitizeFileName(systemId)
        val safeMediaType = sanitizeFileName(mediaType)
        val safeBase = sanitizeFileName(baseName)
        val safeExt = sanitizeExt(extension)
        val fileName = "$safeBase.$safeExt"
        if (!customTreeUri.isNullOrBlank()) {
            val saved = saveToSafTree(
                context = context,
                treeUri = Uri.parse(customTreeUri),
                segments = listOf("media", safeSystem, safeMediaType),
                fileName = fileName,
                mimeType = mimeForExtension(safeExt),
                bytes = bytes
            )
            if (saved != null) return saved
        }
        return runCatching {
            val root = defaultRootDir(context)
            val dir = File(root, "media/$safeSystem/$safeMediaType")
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
        val sysDir = File(root, "media/$systemId")
        if (!sysDir.isDirectory) return SystemMediaIndex()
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
        return SystemMediaIndex(
            covers = readType(MEDIA_COVERS),
            screenshots = readType(MEDIA_SCREENSHOTS),
            marquees = readType(MEDIA_MARQUEES),
            fanart = readType(MEDIA_FANART),
            titlescreens = readType(MEDIA_TITLESCREENS),
            physicalMedia = readType(MEDIA_PHYSICAL),
            boxes3d = readType(MEDIA_3DBOXES),
            miximages = readType(MEDIA_MIXIMAGES),
            videos = readType(MEDIA_VIDEOS, VIDEO_EXTENSIONS)
        )
    }

    private fun scanSafSystemMedia(context: Context, treeUri: Uri, systemId: String): SystemMediaIndex {
        val mediaDocId = findChildDir(context, treeUri, DocumentsContract.getTreeDocumentId(treeUri), "media")
            ?: return SystemMediaIndex()
        val sysDocId = findChildDir(context, treeUri, mediaDocId, systemId) ?: return SystemMediaIndex()
        val mediaTypeDirs = queryChildren(context, treeUri, sysDocId).filter { it.isDirectory }

        fun readType(folder: String, extensions: Set<String> = IMAGE_EXTENSIONS): Map<String, String> {
            val dir = mediaTypeDirs.firstOrNull { it.name.equals(folder, ignoreCase = true) } ?: return emptyMap()
            return queryChildren(context, treeUri, dir.docId)
                .filter { !it.isDirectory && GameLibraryUtils.fileExtension(it.name) in extensions }
                .associate { GameLibraryUtils.romBaseName(it.name).lowercase(Locale.ROOT) to it.uri.toString() }
        }
        return SystemMediaIndex(
            covers = readType(MEDIA_COVERS),
            screenshots = readType(MEDIA_SCREENSHOTS),
            marquees = readType(MEDIA_MARQUEES),
            fanart = readType(MEDIA_FANART),
            titlescreens = readType(MEDIA_TITLESCREENS),
            physicalMedia = readType(MEDIA_PHYSICAL),
            boxes3d = readType(MEDIA_3DBOXES),
            miximages = readType(MEDIA_MIXIMAGES),
            videos = readType(MEDIA_VIDEOS, VIDEO_EXTENSIONS)
        )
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
        val localFiles = mutableListOf<File>()
        runCatching {
            val mediaRoot = File(defaultRootDir(context), "media")
            if (mediaRoot.isDirectory) {
                mediaRoot.listFiles()?.filter { it.isDirectory }?.forEach { sysDir ->
                    val videoDir = File(sysDir, MEDIA_VIDEOS)
                    if (videoDir.isDirectory) {
                        videoDir.listFiles()?.filter { it.isFile }?.let { localFiles += it }
                    }
                }
            }
        }
        val safVideos = mutableListOf<SafChild>()
        if (!customTreeUri.isNullOrBlank()) {
            runCatching {
                val treeUri = Uri.parse(customTreeUri)
                val mediaDocId = findChildDir(context, treeUri, DocumentsContract.getTreeDocumentId(treeUri), "media")
                    ?: return@runCatching
                queryChildren(context, treeUri, mediaDocId).filter { it.isDirectory }.forEach { sysDir ->
                    val videosDocId = findChildDir(context, treeUri, sysDir.docId, MEDIA_VIDEOS) ?: return@forEach
                    safVideos += queryChildren(context, treeUri, videosDocId).filter { !it.isDirectory }
                }
            }
        }
        val total = localFiles.size + safVideos.size
        var processed = 0
        var deleted = 0
        localFiles.forEach { f ->
            processed++
            onProgress?.invoke(processed, total, f.name)
            if (runCatching { f.delete() }.getOrDefault(false)) deleted++
            val parent = f.parentFile
            if (parent != null && parent.list()?.isEmpty() == true) runCatching { parent.delete() }
        }
        safVideos.forEach { child ->
            processed++
            onProgress?.invoke(processed, total, child.name)
            if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, child.uri) }.getOrDefault(false)) {
                deleted++
            }
        }
        return deleted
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
        var deleted = 0
        // 1. Default file system storage
        runCatching {
            val root = defaultRootDir(context)
            deleted += cleanOrphanedMediaInDir(File(root, "media"), validBaseKeysBySystem, onProgress)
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
                            deleted += removed
                            writeSystemMetadata(context, null, sysId, filtered)
                        }
                    }
                }
            }
        }
        // 2. Custom SAF data tree if configured
        if (!customTreeUri.isNullOrBlank()) {
            runCatching {
                val treeUri = Uri.parse(customTreeUri)
                val mediaDocId = findChildDir(context, treeUri, DocumentsContract.getTreeDocumentId(treeUri), "media")
                    ?: return@runCatching
                val safEntries = mutableListOf<Pair<String, SafChild>>()
                queryChildren(context, treeUri, mediaDocId).filter { it.isDirectory }.forEach { sysDir ->
                    queryChildren(context, treeUri, sysDir.docId).filter { it.isDirectory }.forEach { typeDir ->
                        queryChildren(context, treeUri, typeDir.docId).filter { !it.isDirectory }.forEach { file ->
                            safEntries += sysDir.name to file
                        }
                    }
                }
                val total = safEntries.size
                safEntries.forEachIndexed { idx, (sysName, file) ->
                    onProgress?.invoke(idx + 1, total, file.name)
                    val validKeys = validBaseKeysBySystem[sysName].orEmpty()
                    val key = GameLibraryUtils.romBaseName(file.name).lowercase(Locale.ROOT)
                    if (key !in validKeys) {
                        if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, file.uri) }.getOrDefault(false)) {
                            deleted++
                        }
                    }
                }
            }
        }
        return deleted
    }

    internal fun cleanOrphanedMediaInDir(
        mediaRoot: File,
        validBaseKeysBySystem: Map<String, Set<String>>,
        onProgress: ((processed: Int, total: Int, currentName: String) -> Unit)? = null
    ): Int {
        if (!mediaRoot.isDirectory) return 0
        val allFiles = mutableListOf<Pair<String, File>>()
        mediaRoot.listFiles()?.filter { it.isDirectory }?.forEach { sysDir ->
            sysDir.listFiles()?.filter { it.isDirectory }?.forEach { typeDir ->
                typeDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                    allFiles += sysDir.name to file
                }
            }
        }
        val total = allFiles.size
        var deleted = 0
        allFiles.forEachIndexed { idx, (sysName, file) ->
            onProgress?.invoke(idx + 1, total, file.name)
            val validKeys = validBaseKeysBySystem[sysName].orEmpty()
            val key = GameLibraryUtils.romBaseName(file.name).lowercase(Locale.ROOT)
            if (key !in validKeys && file.delete()) {
                deleted++
            }
        }
        mediaRoot.listFiles()?.filter { it.isDirectory }?.forEach { sysDir ->
            sysDir.listFiles()?.filter { it.isDirectory }?.forEach { typeDir ->
                if (typeDir.list()?.isEmpty() == true) typeDir.delete()
            }
            if (sysDir.list()?.isEmpty() == true) sysDir.delete()
        }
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
                    useFileNameAsTitle = obj.optBoolean("useFileNameAsTitle", false),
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
                if (m.useFileNameAsTitle) put("useFileNameAsTitle", true)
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
        bytes: ByteArray
    ): String? = runCatching {
        var currentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        for (segment in segments) {
            currentDocId = findOrCreateChildDir(context, treeUri, currentDocId, segment) ?: return null
        }
        val existing = queryChildren(context, treeUri, currentDocId)
            .firstOrNull { !it.isDirectory && it.name.equals(fileName, ignoreCase = true) }
        val targetUri = existing?.uri ?: DocumentsContract.createDocument(
            context.contentResolver,
            DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDocId),
            mimeType,
            fileName
        ) ?: return null
        context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
            out.write(bytes)
        } ?: return null
        targetUri.toString()
    }.getOrNull()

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

    private fun findChildDir(context: Context, treeUri: Uri, parentDocId: String, name: String): String? =
        queryChildren(context, treeUri, parentDocId)
            .firstOrNull { it.isDirectory && it.name.equals(name, ignoreCase = true) }
            ?.docId

    private val safDirLock = Any()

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
            findChildDir(context, treeUri, parentDocId, name)?.let { return@synchronized it }
            val created = runCatching {
                DocumentsContract.createDocument(
                    context.contentResolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId),
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    name
                )
            }.getOrNull() ?: return@synchronized findChildDir(context, treeUri, parentDocId, name)
            runCatching { DocumentsContract.getDocumentId(created) }.getOrNull()
        }

    private fun mimeForExtension(ext: String): String = when (ext.lowercase(Locale.ROOT)) {
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        else -> "image/png"
    }
}
