package com.example.reader.data.parser

import android.net.Uri
import com.example.reader.domain.model.ParsedBook

/**
 * Every format (TXT, EPUB, PDF, FB2...) implements this.
 * This is the swap-point mentioned in the project structure:
 * adding a new format means adding a new parser, nothing else changes.
 */
interface BookParser {
    /** Returns true if this parser can handle the given file. */
    fun canParse(fileName: String): Boolean

    /** Parses the file at the given URI into a format-agnostic ParsedBook. */
    suspend fun parse(uri: Uri): ParsedBook
}
