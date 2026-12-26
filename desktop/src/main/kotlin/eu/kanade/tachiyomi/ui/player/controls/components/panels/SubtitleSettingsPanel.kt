package eu.kanade.tachiyomi.ui.player.controls.components.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.SubtitleStyleSettings

data class SubColorPreset(val hex: String, val color: Color)

val SUB_TEXT_COLOR_PRESETS = listOf(
    SubColorPreset("#FFFFFFFF", Color.White),
    SubColorPreset("#FFFFFF00", Color(0xFFFFFF00)),
    SubColorPreset("#FF00FFFF", Color(0xFF00FFFF)),
    SubColorPreset("#FF69F0AE", Color(0xFF69F0AE)),
    SubColorPreset("#FFCCCCCC", Color(0xFFCCCCCC)),
)

val SUB_BORDER_COLOR_PRESETS = listOf(
    SubColorPreset("#FF000000", Color.Black),
    SubColorPreset("#FF303030", Color(0xFF303030)),
    SubColorPreset("#FFFFFFFF", Color.White),
    SubColorPreset("#FF0D47A1", Color(0xFF0D47A1)),
    SubColorPreset("#FFB71C1C", Color(0xFFB71C1C)),
)

val SUB_FONT_PRESETS = listOf("", "Segoe UI", "Arial", "Roboto", "Consolas", "Georgia")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleStyleSection(
    subStyle: SubtitleStyleSettings,
    subFont: String,
    subMarginY: Int,
    onChange: (SubtitleStyleSettings) -> Unit,
    onFontChange: (String) -> Unit,
    onMarginYChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringRes("player_sheets_subtitles_settings_title", "Subtitles settings"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
            onClick = {
                onChange(SubtitleStyleSettings())
                onFontChange("")
                onMarginYChange(22)
            },
        ) {
            Text(stringRes("action_reset", "Reset"))
        }
    }
    Text(
        stringRes("desktop_sub_font", "Subtitle font"),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SUB_FONT_PRESETS.forEach { preset ->
            FilterChip(
                selected = subFont.equals(preset, ignoreCase = true),
                onClick = { onFontChange(preset) },
                label = {
                    Text(
                        preset.ifBlank { stringRes("label_default", "Default") },
                        fontSize = 11.sp,
                    )
                },
            )
        }
    }
    Text(
        "${stringRes("desktop_sub_margin_y", "Vertical margin")}: $subMarginY",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subMarginY.toFloat().coerceIn(0f, 150f),
        onValueChange = { onMarginYChange(it.toInt()) },
        valueRange = 0f..150f,
    )
    Text(
        "${stringRes("player_sheets_sub_typography_font_size", "Font size")}: ${subStyle.fontSize}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.fontSize.toFloat(),
        onValueChange = { onChange(subStyle.copy(fontSize = it.toInt())) },
        valueRange = 20f..100f,
    )
    Text(
        "${stringRes("player_sheets_sub_position", "Position")}: ${subStyle.pos}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.pos.toFloat(),
        onValueChange = { onChange(subStyle.copy(pos = it.toInt())) },
        valueRange = 50f..120f,
    )
    Text(
        "${stringRes("player_sheets_sub_typography_border_size", "Border size")}: ${subStyle.borderSize}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.borderSize.toFloat(),
        onValueChange = { onChange(subStyle.copy(borderSize = it.toInt())) },
        valueRange = 0f..10f,
    )
    Text(
        "${stringRes("desktop_sub_shadow", "Shadow offset")}: ${subStyle.shadowOffset}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.shadowOffset.toFloat().coerceIn(0f, 10f),
        onValueChange = { onChange(subStyle.copy(shadowOffset = it.toInt())) },
        valueRange = 0f..10f,
    )
    val bgPct = subStyle.backgroundAlpha * 100 / 255
    Text(
        "${stringRes("desktop_sub_bg_alpha", "Background box opacity")}: $bgPct%",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.backgroundAlpha.toFloat(),
        onValueChange = { onChange(subStyle.copy(backgroundAlpha = it.toInt())) },
        valueRange = 0f..255f,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = subStyle.bold,
            onClick = { onChange(subStyle.copy(bold = !subStyle.bold)) },
            label = { Text(stringRes("desktop_subtitles_bold", "Bold"), fontWeight = FontWeight.Bold) },
        )
        FilterChip(
            selected = subStyle.italic,
            onClick = { onChange(subStyle.copy(italic = !subStyle.italic)) },
            label = { Text(stringRes("desktop_subtitles_italic", "Italic"), fontStyle = FontStyle.Italic) },
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringRes("desktop_sub_override_ass", "Override ASS/SSA styles"),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = subStyle.overrideAss,
            onCheckedChange = { onChange(subStyle.copy(overrideAss = it)) },
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringRes("player_sheets_subtitles_color_text", "Text"),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
    ColorSwatchRow(
        presets = SUB_TEXT_COLOR_PRESETS,
        selectedHex = subStyle.colorHex,
        onSelect = { hex -> onChange(subStyle.copy(colorHex = hex)) },
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringRes("desktop_sub_border_color", "Border color"),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
    ColorSwatchRow(
        presets = SUB_BORDER_COLOR_PRESETS,
        selectedHex = subStyle.borderColorHex,
        onSelect = { hex -> onChange(subStyle.copy(borderColorHex = hex)) },
    )
}

@Composable
fun ColorSwatchRow(
    presets: List<SubColorPreset>,
    selectedHex: String,
    onSelect: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { preset ->
            val selected = selectedHex.equals(preset.hex, ignoreCase = true)
            val isDarkSwatch = preset.color.red + preset.color.green + preset.color.blue < 1.2f
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(preset.color)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.6f),
                        shape = CircleShape,
                    )
                    .clickable { onSelect(preset.hex) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isDarkSwatch) Color.White else Color.Black,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
