package eu.kanade.tachiyomi.ui.player.controls.components.panels

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.player.components.ExpandableCard
import eu.kanade.presentation.player.components.TintedSliderItem
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Palette

/**
 * 1:1 desktop port of Android's `SubtitleSettingsColorsCard`.
 */
@Composable
fun SubtitleSettingsColorsCard(
    textColorHex: String,
    borderColorHex: String,
    backgroundColorHex: String,
    onColorChange: (SubColorType, String) -> Unit,
    onResetColor: (SubColorType) -> Unit,
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
) {
    var isExpanded by remember { mutableStateOf(true) }
    var currentColorType by remember { mutableStateOf(SubColorType.Text) }

    val currentColor = parseHexColorArgb(
        when (currentColorType) {
            SubColorType.Text -> textColorHex
            SubColorType.Border -> borderColorHex
            SubColorType.Background -> backgroundColorHex
        },
    )

    ExpandableCard(
        isExpanded = isExpanded,
        onExpand = { isExpanded = it },
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(MaterialSymbols.Rounded.Palette, contentDescription = null)
                Text(stringRes("player_sheets_sub_colors_title", "Colors"))
            }
        },
        modifier = modifier.widthIn(max = 520.dp),
        colors = colors,
    ) {
        Column {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 4.dp, end = 12.dp),
            ) {
                SubColorType.entries.forEach { type ->
                    IconToggleButton(
                        checked = currentColorType == type,
                        onCheckedChange = { currentColorType = type },
                    ) {
                        Icon(
                            imageVector = when (type) {
                                SubColorType.Text -> Icons.Default.FormatColorText
                                SubColorType.Border -> Icons.Default.BorderColor
                                SubColorType.Background -> Icons.Default.FormatColorFill
                            },
                            contentDescription = stringRes(type.titleKey, type.defaultLabel),
                        )
                    }
                }
                Text(stringRes(currentColorType.titleKey, currentColorType.defaultLabel))
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onResetColor(currentColorType) }) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.FormatColorReset, contentDescription = null)
                        Text(stringRes("action_reset", "Reset"))
                    }
                }
            }
            SubtitlesColorPicker(
                color = currentColor,
                onColorChange = { updated ->
                    onColorChange(currentColorType, updated.toColorHexString())
                },
            )
        }
    }
}

enum class SubColorType(
    val titleKey: String,
    val defaultLabel: String,
    val property: String,
) {
    Text("player_sheets_subtitles_color_text", "Text", "sub-color"),
    Border("player_sheets_subtitles_color_border", "Border", "sub-outline-color"),
    Background("player_sheets_subtitles_color_background", "Background", "sub-back-color"),
}

fun Int.argbAlpha(): Int = (this ushr 24) and 0xFF
fun Int.argbRed(): Int = (this ushr 16) and 0xFF
fun Int.argbGreen(): Int = (this ushr 8) and 0xFF
fun Int.argbBlue(): Int = this and 0xFF

fun Int.copyAsArgb(
    alpha: Int = this.argbAlpha(),
    red: Int = this.argbRed(),
    green: Int = this.argbGreen(),
    blue: Int = this.argbBlue(),
): Int = ((alpha and 0xFF) shl 24) or
    ((red and 0xFF) shl 16) or
    ((green and 0xFF) shl 8) or
    (blue and 0xFF)

fun Int.toColorHexString(): String = "#%08X".format(this)

fun parseHexColorArgb(hex: String, fallback: Int = 0xFFFFFFFF.toInt()): Int {
    val clean = hex.trim().removePrefix("#")
    return when (clean.length) {
        6 -> runCatching { (0xFF000000L or clean.toLong(16)).toInt() }.getOrDefault(fallback)
        8 -> runCatching { clean.toLong(16).toInt() }.getOrDefault(fallback)
        else -> fallback
    }
}

@Composable
fun SubtitlesColorPicker(
    color: Int,
    onColorChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TintedSliderItem(
            label = stringRes("player_sheets_sub_color_red", "Red"),
            value = color.argbRed(),
            valueText = color.argbRed().toString(),
            onChange = { onColorChange(color.copyAsArgb(red = it)) },
            max = 255,
            tint = Color.Red,
        )
        TintedSliderItem(
            label = stringRes("player_sheets_sub_color_green", "Green"),
            value = color.argbGreen(),
            valueText = color.argbGreen().toString(),
            onChange = { onColorChange(color.copyAsArgb(green = it)) },
            max = 255,
            tint = Color.Green,
        )
        TintedSliderItem(
            label = stringRes("player_sheets_sub_color_blue", "Blue"),
            value = color.argbBlue(),
            valueText = color.argbBlue().toString(),
            onChange = { onColorChange(color.copyAsArgb(blue = it)) },
            max = 255,
            tint = Color.Blue,
        )
        TintedSliderItem(
            label = stringRes("player_sheets_sub_color_alpha", "Alpha"),
            value = color.argbAlpha(),
            valueText = color.argbAlpha().toString(),
            onChange = { onColorChange(color.copyAsArgb(alpha = it)) },
            max = 255,
            tint = Color.White,
        )
    }
}
