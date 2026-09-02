package com.example.reader.data.repository

import android.content.Context
import com.example.reader.domain.model.FontFamilyOption
import com.example.reader.domain.model.ReaderTheme
import com.example.reader.domain.model.ReadingSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SharedPreferences-backed reading settings. Kept in a StateFlow (loaded once
 * at construction, updated + persisted together on every change) rather than
 * observing SharedPreferences directly — this app has exactly one writer
 * (ReaderSettingsSheet, via ReaderViewModel) and one long-lived instance of
 * this repository, so there's no other process/component to stay in sync
 * with; a change-listener callbackFlow would be solving a problem this app
 * doesn't have.
 */
class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<ReadingSettings> = _settings.asStateFlow()

    fun setFontFamily(fontFamily: FontFamilyOption) = update { it.copy(fontFamily = fontFamily) }

    fun setFontSize(fontSizeSp: Int) = update {
        it.copy(
            fontSizeSp = fontSizeSp.coerceIn(
                ReadingSettings.MIN_FONT_SIZE_SP,
                ReadingSettings.MAX_FONT_SIZE_SP
            )
        )
    }

    fun setLineSpacing(multiplier: Float) = update {
        it.copy(
            lineSpacingMultiplier = multiplier.coerceIn(
                ReadingSettings.MIN_LINE_SPACING,
                ReadingSettings.MAX_LINE_SPACING
            )
        )
    }

    fun setTheme(theme: ReaderTheme) = update { it.copy(theme = theme) }

    private fun update(transform: (ReadingSettings) -> ReadingSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        persist(updated)
    }

    private fun loadSettings(): ReadingSettings {
        val defaults = ReadingSettings()
        return ReadingSettings(
            fontFamily = prefs.getString(KEY_FONT_FAMILY, null).toEnumOrDefault(defaults.fontFamily),
            fontSizeSp = prefs.getInt(KEY_FONT_SIZE, defaults.fontSizeSp),
            lineSpacingMultiplier = prefs.getFloat(KEY_LINE_SPACING, defaults.lineSpacingMultiplier),
            theme = prefs.getString(KEY_THEME, null).toEnumOrDefault(defaults.theme)
        )
    }

    private fun persist(settings: ReadingSettings) {
        prefs.edit()
            .putString(KEY_FONT_FAMILY, settings.fontFamily.name)
            .putInt(KEY_FONT_SIZE, settings.fontSizeSp)
            .putFloat(KEY_LINE_SPACING, settings.lineSpacingMultiplier)
            .putString(KEY_THEME, settings.theme.name)
            .apply()
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T =
        this?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    companion object {
        private const val PREFS_NAME = "reader_settings"
        private const val KEY_FONT_FAMILY = "font_family"
        private const val KEY_FONT_SIZE = "font_size_sp"
        private const val KEY_LINE_SPACING = "line_spacing"
        private const val KEY_THEME = "theme"
    }
}
