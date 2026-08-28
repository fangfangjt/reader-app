package com.example.reader.ui.reader

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reader.data.local.entity.Book
import com.example.reader.data.parser.BookParser
import com.example.reader.data.repository.LibraryRepository
import com.example.reader.data.repository.ProgressRepository
import com.example.reader.data.repository.SettingsRepository
import com.example.reader.domain.model.FontFamilyOption
import com.example.reader.domain.model.ParsedBook
import com.example.reader.domain.model.ReaderTheme
import com.example.reader.domain.model.ReadingSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReaderUiState(
    val book: Book? = null,
    val parsedBook: ParsedBook? = null,
    val characterOffset: Int = 0,
    val isLoading: Boolean = true
)

class ReaderViewModel(
    private val libraryRepository: LibraryRepository,
    private val progressRepository: ProgressRepository,
    private val parsers: List<BookParser>,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    val readingSettings: StateFlow<ReadingSettings> = settingsRepository.settings

    fun loadBook(bookId: Long) {
        viewModelScope.launch {
            val book = libraryRepository.getBook(bookId) ?: return@launch
            val parser = parsers.firstOrNull { it.canParse(book.filePath) }
                ?: error("No parser available for ${book.format}")

            val parsed = parser.parse(Uri.parse(book.filePath))
            val progress = progressRepository.getProgress(bookId)

            _uiState.value = ReaderUiState(
                book = book,
                parsedBook = parsed,
                characterOffset = progress?.characterOffset ?: 0,
                isLoading = false
            )
        }
    }

    fun onProgressChanged(characterOffset: Int, totalLength: Int) {
        val bookId = _uiState.value.book?.id ?: return
        val percent = if (totalLength > 0) characterOffset.toFloat() / totalLength else 0f

        viewModelScope.launch {
            progressRepository.saveProgress(bookId, characterOffset, percent)
        }
    }

    fun setFontFamily(fontFamily: FontFamilyOption) = settingsRepository.setFontFamily(fontFamily)

    fun setFontSize(fontSizeSp: Int) = settingsRepository.setFontSize(fontSizeSp)

    fun setLineSpacing(multiplier: Float) = settingsRepository.setLineSpacing(multiplier)

    fun setTheme(theme: ReaderTheme) = settingsRepository.setTheme(theme)
}
