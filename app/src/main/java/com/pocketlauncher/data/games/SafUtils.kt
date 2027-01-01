package com.pocketlauncher.data.games

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

/**
 * Unified SAF document child entry used across [GameHubStorage], [GameLibraryRepository],
 * and [EsDeThemeLoader].
 */
data class SafChild(
    val docId: String,
    val name: String,
    val isDirectory: Boolean,
    val uri: Uri,
    val sizeBytes: Long = 0L
)

object SafUtils {
    /**
     * Queries direct children of [parentDocId] inside [treeUri].
     * Returns `null` (never an empty list) when the ContentResolver query fails or returns a null
     * cursor, so callers never mistake a transient SAF failure for an empty/missing directory.
     */
    fun queryChildrenStrict(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        includeSize: Boolean = true
    ): List<SafChild>? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = if (includeSize) {
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
        } else {
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
        }
        return runCatching {
            val cursor = context.contentResolver.query(childrenUri, projection, null, null, null)
                ?: return@runCatching null
            cursor.use { c ->
                val result = mutableListOf<SafChild>()
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = if (includeSize) c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE) else -1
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

    fun queryChildren(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        includeSize: Boolean = true
    ): List<SafChild> = queryChildrenStrict(context, treeUri, parentDocId, includeSize).orEmpty()

    internal fun matchesChild(
        childName: String,
        isDirectory: Boolean,
        targetName: String,
        directoryOnly: Boolean? = null
    ): Boolean = (directoryOnly == null || isDirectory == directoryOnly) &&
        childName.equals(targetName, ignoreCase = true)

    internal fun findChildByName(
        children: List<SafChild>,
        name: String,
        directoryOnly: Boolean? = null
    ): SafChild? = children.firstOrNull { child ->
        matchesChild(child.name, child.isDirectory, name, directoryOnly)
    }
}
