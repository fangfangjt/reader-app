package com.example.reader.domain.model

/**
 * Format-agnostic representation of a book's content once parsed.
 * Every format parser (TXT, EPUB, PDF...) converts into this shape,
 * so the reader UI never needs to know what format it came from.
 */
data class ParsedBook(
    val title: String,
    val author: String? = null,
    val chapters: List<Chapter>
)

data class Chapter(
    val title: String?,
    val text: String
)
