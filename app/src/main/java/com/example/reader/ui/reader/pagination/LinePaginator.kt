package com.example.reader.ui.reader.pagination

import com.example.reader.domain.model.Chapter

/** [start, end) into a chapter's text — matches String.substring(start, end) directly. */
data class TextSpan(val start: Int, val end: Int) {
    init { require(end >= start) }
}

data class Page(val chapterIndex: Int, val span: TextSpan)

/** [top, bottom) vertical extent and [start, end) text extent of one laid-out line. */
data class LineMetrics(val start: Int, val end: Int, val top: Float, val bottom: Float)

/**
 * Pure page-break logic: given a chapter's real line metrics (top/bottom/
 * start/end per line, from an actual text layout measurement) and the
 * available page height, decides where to cut pages. Has no Android/Compose
 * dependency on purpose, kept separate from the TextMeasurer call that
 * produces LineMetrics (Paginator.kt) — same split as EpubDocumentParser vs
 * EpubParser: the part that varies with real font shaping needs Android,
 * the part that decides page boundaries from the results doesn't, so only
 * this half is unit-tested outside an Android build.
 */
object LinePaginator {

    fun paginate(lines: List<LineMetrics>, pageHeightPx: Float): List<TextSpan> {
        if (lines.isEmpty()) return listOf(TextSpan(0, 0))

        val spans = mutableListOf<TextSpan>()
        var pageStartIndex = 0

        for (i in lines.indices) {
            val pageTop = lines[pageStartIndex].top
            val heightSoFar = lines[i].bottom - pageTop
            // A line taller than the whole page still has to go on a page by
            // itself (i > pageStartIndex guards that: never cut before the
            // page's first line has been placed, or no page would progress).
            if (heightSoFar > pageHeightPx && i > pageStartIndex) {
                spans.add(TextSpan(lines[pageStartIndex].start, lines[i - 1].end))
                pageStartIndex = i
            }
        }
        spans.add(TextSpan(lines[pageStartIndex].start, lines.last().end))
        return spans
    }

    /** Chapters are joined with this separator for progress-offset purposes (matches the old scrolling reader's chapter join). */
    const val CHAPTER_SEPARATOR_LENGTH = 2 // "\n\n"

    fun totalLength(chapters: List<Chapter>): Int {
        if (chapters.isEmpty()) return 0
        return chapters.sumOf { it.text.length } + (chapters.size - 1) * CHAPTER_SEPARATOR_LENGTH
    }

    /** Maps a (chapterIndex, offset within that chapter's text) to an offset into the whole book. */
    fun globalOffset(chapters: List<Chapter>, chapterIndex: Int, localOffset: Int): Int {
        var offset = 0
        for (i in 0 until chapterIndex) offset += chapters[i].text.length + CHAPTER_SEPARATOR_LENGTH
        return offset + localOffset
    }

    /** Finds the page covering (or just before) a saved whole-book character offset, for restoring reading position. */
    fun pageIndexForOffset(pages: List<Page>, chapters: List<Chapter>, targetOffset: Int): Int {
        if (pages.isEmpty()) return 0
        var result = 0
        for (i in pages.indices) {
            val pageStart = globalOffset(chapters, pages[i].chapterIndex, pages[i].span.start)
            if (pageStart <= targetOffset) result = i else break
        }
        return result
    }
}
