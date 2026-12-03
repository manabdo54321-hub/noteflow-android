package com.noteflow.app.features.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract

/**
 * بيقرا مجلد Obsidian (اللي المستخدم بيختاره من SAF) ويرجّع كل ملفات .md
 * اللي جواه، من غير مكتبة DocumentFile. بيتجاهل .obsidian و .trash وأي
 * مجلد مخفي، وفيه حدود للأمان عشان ما يلفّش في مجلد ضخم بلا نهاية.
 */
object ObsidianVaultReader {

    private const val MAX_FILES = 5000
    private const val MAX_DEPTH = 12

    data class MarkdownFile(val path: String, val text: String)

    fun read(resolver: ContentResolver, treeUri: Uri): List<MarkdownFile> {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val results = mutableListOf<MarkdownFile>()
        walk(resolver, treeUri, rootId, "", 0, results)
        return results
    }

    private fun walk(
        resolver: ContentResolver,
        treeUri: Uri,
        documentId: String,
        prefix: String,
        depth: Int,
        out: MutableList<MarkdownFile>
    ) {
        if (depth > MAX_DEPTH || out.size >= MAX_FILES) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val children = mutableListOf<Triple<String, String, String>>()
        try {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2) ?: ""
                    children.add(Triple(id, name, mime))
                }
            }
        } catch (e: Exception) {
            return
        }

        for ((id, name, mime) in children) {
            if (out.size >= MAX_FILES) return
            val path = if (prefix.isEmpty()) name else "$prefix/$name"
            if (ObsidianImportFormat.shouldSkipPath(path)) continue
            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                walk(resolver, treeUri, id, path, depth + 1, out)
            } else if (name.lowercase().endsWith(".md") || name.lowercase().endsWith(".markdown")) {
                val text = try {
                    resolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(treeUri, id))
                        ?.bufferedReader()?.use { it.readText() }
                } catch (e: Exception) {
                    null
                }
                if (text != null) out.add(MarkdownFile(path, text))
            }
        }
    }
}
