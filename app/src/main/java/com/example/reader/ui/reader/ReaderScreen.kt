package com.example.reader.ui.reader

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reader.domain.model.FontFamilyOption
import com.example.reader.domain.model.ReaderTheme
import com.example.reader.ui.reader.components.ReaderSettingsSheet
import com.example.reader.ui.reader.pagination.LinePaginator
import com.example.reader.ui.reader.pagination.Page
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    bookId: Long,
    onBack: () -> Unit
) {
    LaunchedEffect(bookId) { viewModel.loadBook(bookId) }

    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.readingSettings.collectAsState()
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
            val chapters = state.parsedBook?.chapters.orEmpty()
            val readerTextStyle = TextStyle(
                fontFamily = settings.fontFamily.toComposeFontFamily(),
                fontSize = settings.fontSizeSp.sp,
                lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp,
                color = settings.theme.textColor()
            )

            // Tracks where the reader currently is independent of the saved
            // ReadingProgress: state.characterOffset only reflects the offset
            // from when the book was first opened this session, so if we used
            // it directly as the pagination-restore target, changing a
            // setting mid-read (which re-triggers pagination below) would
            // jump the reader back to that original position instead of
            // staying where they actually are. Reset only when a different
            // book is opened.
            var currentGlobalOffset by remember(state.book?.id) {
                mutableStateOf(state.characterOffset)
            }

            val textMeasurer = rememberTextMeasurer()
            val density = LocalDensity.current

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(settings.theme.backgroundColor())
                    .padding(20.dp)
            ) {
                val maxWidthPx = with(density) { maxWidth.roundToPx() }
                val maxHeightPx = with(density) { maxHeight.roundToPx() }

                var pages by remember(chapters, readerTextStyle, maxWidthPx, maxHeightPx) {
                    mutableStateOf<List<Page>?>(null)
                }

                LaunchedEffect(chapters, readerTextStyle, maxWidthPx, maxHeightPx) {
                    if (maxWidthPx <= 0 || maxHeightPx <= 0) return@LaunchedEffect
                    pages = if (chapters.isEmpty()) {
                        emptyList()
                    } else {
                        // TextMeasurer.measure() is safe off the main thread — this is
                        // the documented pattern for pre-computing text layout outside
                        // composition (Compose's "Text in Canvas" guide) — which matters
                        // here since pagination re-measures the whole book on layout/
                        // settings changes.
                        withContext(Dispatchers.Default) {
                            Paginator.paginate(textMeasurer, chapters, readerTextStyle, maxWidthPx, maxHeightPx)
                        }
                    }
                }

                val currentPages = pages
                when {
                    currentPages == null -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    currentPages.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("This book has no readable content.")
                        }
                    }
                    else -> {
                        val targetPageIndex = remember(currentPages) {
                            LinePaginator.pageIndexForOffset(currentPages, chapters, currentGlobalOffset)
                                .coerceIn(0, currentPages.size - 1)
                        }
                        val pagerState = rememberPagerState(initialPage = targetPageIndex) { currentPages.size }

                        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { pageIndex ->
                            val page = currentPages[pageIndex]
                            val chapterText = chapters[page.chapterIndex].text
                            val pageText = chapterText.substring(page.span.start, page.span.end)
                            Text(text = pageText, style = readerTextStyle)
                        }

                        LaunchedEffect(pagerState.currentPage, currentPages) {
                            val page = currentPages[pagerState.currentPage]
                            val globalOffset = LinePaginator.globalOffset(chapters, page.chapterIndex, page.span.start)
                            currentGlobalOffset = globalOffset
                            viewModel.onProgressChanged(globalOffset, LinePaginator.totalLength(chapters))
                        }
                    }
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
