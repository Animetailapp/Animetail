package eu.kanade.tachiyomi.ui.player.controls.components.panels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.SubtitleStyleSettings
import eu.kanade.presentation.player.components.ExpandableCard
import eu.kanade.presentation.player.components.ExposedTextDropDownMenu
import eu.kanade.presentation.player.components.SliderItem
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FormatBold
import mihon.icons.materialsymbols.rounded.FormatItalic

/**
 * 1:1 desktop port of Android's `SubtitleSettingsTypographyCard`.
 */
@Composable
fun SubtitleSettingsTypographyCard(
    style: SubtitleStyleSettings,
    selectedFont: String,
    availableFonts: List<String>,
    selectedBorderStyle: SubtitlesBorderStyle,
    onStyleChange: (SubtitleStyleSettings) -> Unit,
    onFontChange: (String) -> Unit,
    onBorderStyleChange: (SubtitlesBorderStyle) -> Unit,
    onResetTypography: () -> Unit,
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
) {
    var isExpanded by remember { mutableStateOf(true) }
    var selectingBorderStyle by remember { mutableStateOf(false) }

    ExpandableCard(
        isExpanded = isExpanded,
        onExpand = { isExpanded = it },
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.FormatColorText, contentDescription = null)
                Text(stringRes("player_sheets_sub_typography_title", "Typography"))
            }
        },
        modifier = modifier.widthIn(max = 520.dp),
        colors = colors,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 4.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconToggleButton(
                    checked = style.bold,
                    onCheckedChange = { onStyleChange(style.copy(bold = it)) },
                ) {
                    Icon(MaterialSymbols.Rounded.FormatBold, contentDescription = null, modifier = Modifier.size(28.dp))
                }
                IconToggleButton(
                    checked = style.italic,
                    onCheckedChange = { onStyleChange(style.copy(italic = it)) },
                ) {
                    Icon(
                        MaterialSymbols.Rounded.FormatItalic,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onResetTypography) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.FormatClear, contentDescription = null)
                        Text(stringRes("action_reset", "Reset"))
                    }
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.FontDownload, contentDescription = null, modifier = Modifier.size(28.dp))
                ExposedTextDropDownMenu(
                    selectedValue = selectedFont,
                    options = availableFonts,
                    label = stringRes("player_sheets_sub_typography_font", "Font"),
                    onValueChangedEvent = onFontChange,
                )
            }
            SliderItem(
                label = stringRes("player_sheets_sub_typography_font_size", "Font size"),
                max = 100,
                min = 1,
                value = style.fontSize,
                valueText = style.fontSize.toString(),
                onChange = { onStyleChange(style.copy(fontSize = it)) },
                icon = { Icon(Icons.Default.FormatSize, contentDescription = null) },
            )
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectingBorderStyle = !selectingBorderStyle }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Icon(Icons.Default.BorderStyle, contentDescription = null)
                    Column {
                        Text(
                            text = stringRes("player_sheets_sub_typography_border_style", "Border style"),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringRes(selectedBorderStyle.titleKey, selectedBorderStyle.defaultLabel),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                DropdownMenu(
                    expanded = selectingBorderStyle,
                    onDismissRequest = { selectingBorderStyle = false },
                ) {
                    SubtitlesBorderStyle.entries.forEach { borderStyle ->
                        DropdownMenuItem(
                            text = { Text(stringRes(borderStyle.titleKey, borderStyle.defaultLabel)) },
                            onClick = {
                                onBorderStyleChange(borderStyle)
                                selectingBorderStyle = false
                            },
                            trailingIcon = {
                                if (selectedBorderStyle == borderStyle) {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                }
                            },
                        )
                    }
                }
            }
            SliderItem(
                label = stringRes("player_sheets_sub_typography_border_size", "Border size"),
                value = style.borderSize,
                valueText = style.borderSize.toString(),
                onChange = { onStyleChange(style.copy(borderSize = it)) },
                max = 100,
                icon = { Icon(Icons.Default.BorderColor, contentDescription = null) },
            )
            SliderItem(
                label = stringRes("player_sheets_subtitles_shadow_offset", "Shadow offset"),
                value = style.shadowOffset,
                valueText = style.shadowOffset.toString(),
                onChange = { onStyleChange(style.copy(shadowOffset = it)) },
                max = 100,
                icon = { Icon(Icons.Default.Layers, contentDescription = null) },
            )
        }
    }
}

enum class SubtitlesBorderStyle(
    val value: String,
    val titleKey: String,
    val defaultLabel: String,
) {
    OutlineAndShadow(
        value = "outline-and-shadow",
        titleKey = "player_sheets_subtitles_border_style_outline_and_shadow",
        defaultLabel = "Outline and shadow",
    ),
    OpaqueBox(
        value = "opaque-box",
        titleKey = "player_sheets_subtitles_border_style_opaque_box",
        defaultLabel = "Opaque box",
    ),
    BackgroundBox(
        value = "background-box",
        titleKey = "player_sheets_subtitles_border_style_background_box",
        defaultLabel = "Background box",
    ),
}
