package com.example.reader.domain.model

/**
 * Reading-page theme (background/text colors while reading a book).
 * Independent of the app's own light/dark theme (ui/theme/AppTheme.kt) —
 * a reader keeps their page theme (e.g. sepia) regardless of system theme,
 * same as Moon+/ReadEra.
 */
enum class ReaderTheme { LIGHT, DARK, SEPIA }

enum class FontFamilyOption { SERIF, SANS_SERIF, MONOSPACE }

/**
 * Framework-agnostic on purpose: mapping these to actual Compose Color/
 * FontFamily values lives in the ui layer, not here.
 */
data class ReadingSettings(
    val fontFamily: FontFamilyOption = FontFamilyOption.SERIF,
    val fontSizeSp: Int = 18,
    val lineSpacingMultiplier: Float = 1.4f,
    val theme: ReaderTheme = ReaderTheme.LIGHT
) {
    companion object {
        const val MIN_FONT_SIZE_SP = 14
        const val MAX_FONT_SIZE_SP = 28
        const val MIN_LINE_SPACING = 1.0f
        const val MAX_LINE_SPACING = 2.0f
    }
}
