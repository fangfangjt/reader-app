package com.example.reader.ui.reader

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    bookId: Long,
    onBack: () -> Unit
) {
    LaunchedEffect(bookId) { viewModel.loadBook(bookId) }

    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.book?.title ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Text("<") }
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
                    .verticalScroll(scrollState)
                    .padding(20.dp)
            ) {
                Text(text = fullText, style = MaterialTheme.typography.bodyLarge)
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
}
