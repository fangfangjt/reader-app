package com.example.reader.ui.reader

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import com.example.reader.domain.model.Chapter
import com.example.reader.ui.reader.pagination.LineMetrics
import com.example.reader.ui.reader.pagination.LinePaginator
import com.example.reader.ui.reader.pagination.Page
import com.example.reader.ui.reader.pagination.TextSpan

/**
 * Android-facing half of pagination: real line breaks depend on font/size/
 * width, so they can't be computed without actually laying out the text via
 * TextMeasurer. This is intentionally thin — it only turns a TextLayoutResult
 * into LineMetrics and hands off to LinePaginator (pure Kotlin) to decide
 * page boundaries, so the only untested part of pagination is this mapping.
 */
object Paginator {

    fun paginate(
        textMeasurer: TextMeasurer,
        chapters: List<Chapter>,
        style: TextStyle,
        maxWidthPx: Int,
        maxHeightPx: Int
    ): List<Page> {
        val pages = mutableListOf<Page>()

        chapters.forEachIndexed { chapterIndex, chapter ->
            if (chapter.text.isEmpty()) {
                pages += Page(chapterIndex, TextSpan(0, 0))
                return@forEachIndexed
            }

            val layout = textMeasurer.measure(
                text = chapter.text,
                style = style,
                constraints = Constraints(maxWidth = maxWidthPx)
            )

            // visibleEnd = false (the default) on purpose: it keeps line end ==
            // next line's start exactly, so pages tile the chapter text with no
            // gaps. visibleEnd = true trims trailing whitespace per line, which
            // would leave those characters unaccounted for at page boundaries.
            val lines = (0 until layout.lineCount).map { i ->
                LineMetrics(
                    start = layout.getLineStart(i),
                    end = layout.getLineEnd(i),
                    top = layout.getLineTop(i),
                    bottom = layout.getLineBottom(i)
                )
            }

            LinePaginator.paginate(lines, maxHeightPx.toFloat()).forEach { span ->
                pages += Page(chapterIndex, span)
            }
        }

        return pages
    }
}
