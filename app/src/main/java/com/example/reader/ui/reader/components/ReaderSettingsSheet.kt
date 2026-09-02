package com.example.reader.ui.reader.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.reader.domain.model.FontFamilyOption
import com.example.reader.domain.model.ReaderTheme
import com.example.reader.domain.model.ReadingSettings
import kotlin.math.roundToInt

/**
 * Font/size/spacing/theme picker, shown from ReaderScreen as a ModalBottomSheet.
 * Purely a settings form: all state lives in ReadingSettings (via ReaderViewModel),
 * this composable just renders it and reports changes upward.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(
    settings: ReadingSettings,
    onFontFamilyChange: (FontFamilyOption) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onThemeChange: (ReaderTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text("Reader settings", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(20.dp))

        Text("Font", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FontFamilyOption.entries.forEach { option ->
                FilterChip(
                    selected = settings.fontFamily == option,
                    onClick = { onFontFamilyChange(option) },
                    label = { Text(option.displayName()) }
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        Text("Font size: ${settings.fontSizeSp}sp", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = settings.fontSizeSp.toFloat(),
            onValueChange = { onFontSizeChange(it.roundToInt()) },
            valueRange = ReadingSettings.MIN_FONT_SIZE_SP.toFloat()..ReadingSettings.MAX_FONT_SIZE_SP.toFloat(),
            // One step per whole sp: (max - min) steps of size 1 needs (max - min - 1)
            // intermediate marks, since `steps` excludes the two endpoints.
            steps = ReadingSettings.MAX_FONT_SIZE_SP - ReadingSettings.MIN_FONT_SIZE_SP - 1
        )
        Spacer(Modifier.height(12.dp))

        Text(
            "Line spacing: ${"%.1f".format(settings.lineSpacingMultiplier)}×",
            style = MaterialTheme.typography.labelLarge
        )
        Slider(
            value = settings.lineSpacingMultiplier,
            onValueChange = onLineSpacingChange,
            valueRange = ReadingSettings.MIN_LINE_SPACING..ReadingSettings.MAX_LINE_SPACING
        )
        Spacer(Modifier.height(20.dp))

        Text("Theme", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderTheme.entries.forEach { theme ->
                FilterChip(
                    selected = settings.theme == theme,
                    onClick = { onThemeChange(theme) },
                    label = { Text(theme.displayName()) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

private fun FontFamilyOption.displayName(): String = when (this) {
    FontFamilyOption.SERIF -> "Serif"
    FontFamilyOption.SANS_SERIF -> "Sans"
    FontFamilyOption.MONOSPACE -> "Mono"
}

private fun ReaderTheme.displayName(): String = when (this) {
    ReaderTheme.LIGHT -> "Light"
    ReaderTheme.DARK -> "Dark"
    ReaderTheme.SEPIA -> "Sepia"
}
