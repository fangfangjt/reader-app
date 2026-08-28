package com.example.reader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.reader.data.local.AppDatabase
import com.example.reader.data.parser.EpubParser
import com.example.reader.data.parser.TxtParser
import com.example.reader.data.repository.LibraryRepository
import com.example.reader.data.repository.ProgressRepository
import com.example.reader.data.repository.SettingsRepository
import com.example.reader.ui.library.LibraryScreen
import com.example.reader.ui.library.LibraryViewModel
import com.example.reader.ui.reader.ReaderScreen
import com.example.reader.ui.reader.ReaderViewModel
import com.example.reader.ui.theme.ReaderAppTheme

/**
 * Minimal manual wiring (no DI framework yet) so the whole pipeline —
 * scan -> list -> open -> render -> save progress — is easy to trace
 * end to end. Swap in Hilt/Koin once the app grows past this milestone.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getInstance(applicationContext)
        val libraryRepository = LibraryRepository(applicationContext, db.bookDao())
        val progressRepository = ProgressRepository(db.progressDao())
        val settingsRepository = SettingsRepository(applicationContext)
        val parsers = listOf(TxtParser(applicationContext), EpubParser(applicationContext))

        setContent {
            ReaderAppTheme {
                var openBookId by remember { mutableStateOf<Long?>(null) }

                val currentBookId = openBookId
                if (currentBookId == null) {
                    val libraryViewModel = remember { LibraryViewModel(libraryRepository) }
                    LibraryScreen(
                        viewModel = libraryViewModel,
                        onBookClick = { book -> openBookId = book.id }
                    )
                } else {
                    val readerViewModel = remember {
                        ReaderViewModel(libraryRepository, progressRepository, parsers, settingsRepository)
                    }
                    ReaderScreen(
                        viewModel = readerViewModel,
                        bookId = currentBookId,
                        onBack = { openBookId = null }
                    )
                }
            }
        }
    }
}
