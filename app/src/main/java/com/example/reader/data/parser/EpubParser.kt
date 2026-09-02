package com.example.reader.data.parser

import android.content.Context
import android.net.Uri
import com.example.reader.data.parser.epub.EpubDocumentParser
import com.example.reader.domain.model.ParsedBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android-facing wrapper: reads the content:// URI into bytes and hands off
 * to [EpubDocumentParser], which does the actual zip/XML work and has no
 * Android dependencies (so it can be exercised outside an Android build).
 */
class EpubParser(private val context: Context) : BookParser {

    override fun canParse(fileName: String): Boolean =
        fileName.endsWith(".epub", ignoreCase = true)

    override suspend fun parse(uri: Uri): ParsedBook = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: ByteArray(0)
        val displayName = queryDisplayName(uri) ?: "Untitled"

        EpubDocumentParser.parse(bytes, fallbackTitle = displayName.removeSuffix(".epub"))
    }

    private fun queryDisplayName(uri: Uri): String? {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        return cursor?.use {
            val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (it.moveToFirst() && nameIndex >= 0) it.getString(nameIndex) else null
        }
    }
}
