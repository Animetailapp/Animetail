package eu.kanade.tachiyomi.ui.player.controls.components.panels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlignVerticalCenter
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditOff
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import eu.kanade.presentation.player.components.ExpandableCard
import eu.kanade.presentation.player.components.SliderItem
import java.util.Locale

/**
 * 1:1 desktop port of Android's `SubtitlesMiscellaneousCard`.
 */
@Composable
fun SubtitlesMiscellaneousCard(
    overrideAss: SubtitleAssOverride,
    subScale: Float,
    subPos: Int,
    onOverrideAssChange: (SubtitleAssOverride) -> Unit,
    onSubScaleChange: (Float) -> Unit,
    onSubPosChange: (Int) -> Unit,
    onResetMisc: () -> Unit,
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
) {
    var isExpanded by remember { mutableStateOf(true) }
    var selectingOverrideAss by remember { mutableStateOf(false) }

    ExpandableCard(
        isExpanded = isExpanded,
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Tune, contentDescription = null)
                Text(stringRes("player_sheets_sub_misc_title", "Miscellaneous"))
            }
        },
        onExpand = { isExpanded = it },
        modifier = modifier.widthIn(max = 520.dp),
        colors = colors,
    ) {
        Column {
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectingOverrideAss = !selectingOverrideAss }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(Icons.Default.BorderStyle, contentDescription = null)
                    Column {
                        Text(
                            text = stringRes("player_sheets_sub_override_ass", "Override ASS subtitles"),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringRes(overrideAss.titleKey, overrideAss.defaultLabel),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                DropdownMenu(
                    expanded = selectingOverrideAss,
                    onDismissRequest = { selectingOverrideAss = false },
                ) {
                    SubtitleAssOverride.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringRes(option.titleKey, option.defaultLabel)) },
                            onClick = {
                                onOverrideAssChange(option)
                                selectingOverrideAss = false
                            },
                            trailingIcon = {
                                if (overrideAss == option) {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                }
                            },
                        )
                    }
                }
            }
            SliderItem(
                label = stringRes("player_sheets_sub_scale", "Subtitle scale"),
                value = subScale,
                valueText = String.format(Locale.US, "%.2f", subScale),
                onChange = onSubScaleChange,
                max = 5f,
                icon = { Icon(Icons.Default.FormatSize, contentDescription = null) },
            )
            SliderItem(
                label = stringRes("player_sheets_sub_position", "Position"),
                value = subPos,
                valueText = subPos.toString(),
                onChange = onSubPosChange,
                max = 150,
                icon = { Icon(Icons.Default.AlignVerticalCenter, contentDescription = null) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onResetMisc) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.EditOff, contentDescription = null)
                        Text(stringRes("action_reset", "Reset"))
                    }
                }
            }
        }
    }
}

enum class SubtitleAssOverride(
    val value: String,
    val titleKey: String,
    val defaultLabel: String,
) {
    No("no", "player_sheets_subtitles_ass_no", "No"),
    Yes("yes", "player_sheets_subtitles_ass_yes", "Yes"),
    Force("force", "player_sheets_subtitles_ass_force", "Force"),
    ;

    companion object {
        fun byValue(raw: String): SubtitleAssOverride =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: No
    }
}
