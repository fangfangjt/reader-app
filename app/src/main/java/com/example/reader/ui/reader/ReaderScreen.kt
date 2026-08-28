package com.example.reader.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reader.domain.model.FontFamilyOption
import com.example.reader.domain.model.ReaderTheme
import com.example.reader.ui.reader.components.ReaderSettingsSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    bookId: Long,
    onBack: () -> Unit
) {
    LaunchedEffect(bookId) { viewModel.loadBook(bookId) }

    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.readingSettings.collectAsState()
    val scrollState = rememberScrollState()
    var showSettingsSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.book?.title ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Text("<") }
                },
                actions = {
                    IconButton(onClick = { showSettingsSheet = true }) { Text("Aa") }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val fullText = state.parsedBook?.chapters?.joinToString("\n\n") { it.text } ?: ""

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(settings.theme.backgroundColor())
                    .verticalScroll(scrollState)
                    .padding(20.dp)
            ) {
                Text(
                    text = fullText,
                    fontFamily = settings.fontFamily.toComposeFontFamily(),
                    fontSize = settings.fontSizeSp.sp,
                    lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp,
                    color = settings.theme.textColor()
                )
            }

            // Simple progress tracking: approximate offset from scroll position.
            // Refined later with per-character position once pagination exists
            // (this is the seam where Moon+-style settings like font size will
            // eventually change how text is measured/paginated).
            LaunchedEffect(scrollState.value, scrollState.maxValue) {
                if (scrollState.maxValue > 0) {
                    val approxOffset = (fullText.length * scrollState.value) / scrollState.maxValue
                    viewModel.onProgressChanged(approxOffset, fullText.length)
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
            ReaderSettingsSheet(
                settings = settings,
                onFontFamilyChange = viewModel::setFontFamily,
                onFontSizeChange = viewModel::setFontSize,
                onLineSpacingChange = viewModel::setLineSpacing,
                onThemeChange = viewModel::setTheme
            )
        }
    }
}

private fun FontFamilyOption.toComposeFontFamily(): FontFamily = when (this) {
    FontFamilyOption.SERIF -> FontFamily.Serif
    FontFamilyOption.SANS_SERIF -> FontFamily.SansSerif
    FontFamilyOption.MONOSPACE -> FontFamily.Monospace
}

private fun ReaderTheme.backgroundColor(): Color = when (this) {
    ReaderTheme.LIGHT -> Color.White
    ReaderTheme.DARK -> Color(0xFF121212)
    ReaderTheme.SEPIA -> Color(0xFFF4ECD8)
}

private fun ReaderTheme.textColor(): Color = when (this) {
    ReaderTheme.LIGHT -> Color(0xFF1B1B1F)
    ReaderTheme.DARK -> Color(0xFFE3E1E5)
    ReaderTheme.SEPIA -> Color(0xFF5B4636)
}
