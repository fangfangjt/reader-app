package com.example.reader.data.parser

import android.content.Context
import android.net.Uri
import com.example.reader.domain.model.Chapter
import com.example.reader.domain.model.ParsedBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class TxtParser(private val context: Context) : BookParser {

    override fun canParse(fileName: String): Boolean =
        fileName.endsWith(".txt", ignoreCase = true)

    override suspend fun parse(uri: Uri): ParsedBook = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream)).readText()
        } ?: ""

        // No chapter markers in plain TXT, so treat the whole file as one chapter.
        // Title falls back to the file name; refine later with a metadata lookup.
        val displayName = queryDisplayName(uri) ?: "Untitled"

        ParsedBook(
            title = displayName.removeSuffix(".txt"),
            author = null,
            chapters = listOf(Chapter(title = null, text = text))
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        return cursor?.use {
            val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (it.moveToFirst() && nameIndex >= 0) it.getString(nameIndex) else null
        }
    }
}
