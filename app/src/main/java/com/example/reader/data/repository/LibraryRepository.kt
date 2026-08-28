package com.example.reader.data.repository

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.reader.data.local.dao.BookDao
import com.example.reader.data.local.entity.Book
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class LibraryRepository(
    private val context: Context,
    private val bookDao: BookDao
) {
    fun observeLibrary(): Flow<List<Book>> = bookDao.observeAll()

    suspend fun getBook(id: Long): Book? = bookDao.getById(id)

    /**
     * Scans a user-chosen folder (via Storage Access Framework) for supported
     * files and inserts any not already in the library. Start simple: TXT only,
     * matching the parser support in this milestone.
     */
    suspend fun scanFolder(folderUri: Uri) = withContext(Dispatchers.IO) {
        val folder = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext
        val supportedExtensions = listOf("txt") // extend as parsers are added

        val found = folder.listFiles().filter { file ->
            val name = file.name ?: return@filter false
            supportedExtensions.any { ext -> name.endsWith(".$ext", ignoreCase = true) }
        }

        val newBooks = found.mapNotNull { file ->
            val path = file.uri.toString()
            if (bookDao.getByPath(path) != null) return@mapNotNull null
            Book(
                title = file.name?.substringBeforeLast(".") ?: "Untitled",
                filePath = path,
                format = file.name?.substringAfterLast(".", "").orEmpty()
            )
        }

        if (newBooks.isNotEmpty()) bookDao.insertAll(newBooks)
    }
}
