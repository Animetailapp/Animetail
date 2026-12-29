package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.ui.reader.viewer.TapZoneMode
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneralSettingsPage(
    settings: AppSettings,
    strings: DesktopStrings,
    tapZoneMode: TapZoneMode,
    autoScrollSpeed: Float,
    useAutoBg: Boolean,
    onSelectBackground: (ReaderBackground) -> Unit,
    onToggleAutoBg: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val verticalNavModes = settings.readerVerticalNavigatorModes
    val flashEnabled = settings.readerFlashOnPageChange
    val flashDurationSteps = (settings.readerFlashDurationMillis / 100).coerceIn(1, 15)
    val flashInterval = settings.readerFlashPageInterval.coerceIn(1, 10)
    val flashColorEntries = listOf(
        "BLACK" to stringRes("pref_flash_style_black", "Black"),
        "WHITE" to stringRes("pref_flash_style_white", "White"),
        "WHITE_BLACK" to stringRes("pref_flash_style_white_black", "White and Black"),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringRes("pref_reader_theme", "Background color"), fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReaderBackground.entries.forEach { bg ->
                FilterChip(
                    selected = !useAutoBg && settings.readerBackground == bg,
                    onClick = { onSelectBackground(bg) },
                    label = { Text(bg.localizedLabel(), fontSize = 11.sp) },
                )
            }
            FilterChip(
                selected = useAutoBg,
                onClick = onToggleAutoBg,
                label = { Text(stringRes("automatic_background", "Auto"), fontSize = 11.sp) },
            )
        }

        ReaderSwitchRow(
            label = stringRes("pref_show_page_number", "Show page number"),
            checked = settings.readerShowPageNumber,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerShowPageNumber = v) } },
        )

        Text(
            stringRes("pref_vertical_navigator", "Use vertical chapter navigator in"),
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ReaderMode.entries.forEach { mode ->
                val selected = mode.name in verticalNavModes
                FilterChip(
                    selected = selected,
                    onClick = {
                        val updated = if (selected) verticalNavModes - mode.name else verticalNavModes + mode.name
                        onUpdateSettings {
                            it.copy(
                                readerExtra = it.readerExtra.copy(
                                    readerVerticalNavigatorModes = updated,
                                    readerVerticalNavigator = updated.isNotEmpty(),
                                ),
                            )
                        }
                    },
                    label = { Text(mode.localizedLabel(), fontSize = 11.sp) },
                )
            }
        }
        if (verticalNavModes.isNotEmpty()) {
            ReaderSwitchRow(
                label = stringRes(
                    "pref_webtoon_vertical_navigator_on_left",
                    "Place vertical navigator on the left side",
                ),
                checked = settings.readerVerticalNavigatorOnLeft,
                onCheckedChange = { v ->
                    onUpdateSettings {
                        it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigatorOnLeft = v))
                    }
                },
            )
            Text(
                "${stringRes("pref_vertical_navigator_height", "Vertical navigator height")}: " +
                    "${settings.readerVerticalNavigatorHeight.coerceIn(65, 100)}%",
                fontSize = 12.sp,
            )
            Slider(
                value = settings.readerVerticalNavigatorHeight.coerceIn(65, 100).toFloat(),
                onValueChange = { v ->
                    onUpdateSettings {
                        it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigatorHeight = v.toInt()))
                    }
                },
                valueRange = 65f..100f,
                steps = 6,
            )
        }

        HorizontalDivider()

        ReaderSwitchRow(
            label = stringRes("pref_fullscreen", "Fullscreen"),
            checked = settings.readerFullscreen,
            onCheckedChange = { v ->
                onUpdateSettings { it.copy(readerExtra = it.readerExtra.copy(readerFullscreen = v)) }
            },
        )
        ReaderSwitchRow(
            label = stringRes("pref_keep_screen_on", "Keep screen on"),
            checked = settings.readerKeepScreenOn,
            onCheckedChange = { v ->
                onUpdateSettings { it.copy(readerExtra = it.readerExtra.copy(readerKeepScreenOn = v)) }
            },
        )
        ReaderSwitchRow(
            label = stringRes("pref_read_with_long_tap", "Show actions on long tap"),
            checked = settings.readerReadWithLongTap,
            onCheckedChange = { v ->
                onUpdateSettings { it.copy(readerExtra = it.readerExtra.copy(readerReadWithLongTap = v)) }
            },
        )
        ReaderSwitchRow(
            label = stringRes("pref_always_show_chapter_transition", "Always show chapter transition"),
            checked = settings.readerShowTransitions,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerShowTransitions = v) } },
        )

        ReaderSwitchRow(
            label = stringRes("pref_flash_page", "Flash on page change"),
            checked = flashEnabled,
            onCheckedChange = { v ->
                onUpdateSettings { it.copy(readerExtra = it.readerExtra.copy(readerFlashOnPageChange = v)) }
            },
        )
        if (flashEnabled) {
            Text(
                "${stringRes("pref_flash_duration", "Flash duration")}: " +
                    stringRes("pref_flash_duration_summary", "%1\$s ms", flashDurationSteps * 100),
                fontSize = 12.sp,
            )
            Slider(
                value = flashDurationSteps.toFloat(),
                onValueChange = { v ->
                    onUpdateSettings {
                        it.copy(readerExtra = it.readerExtra.copy(readerFlashDurationMillis = v.toInt() * 100))
                    }
                },
                valueRange = 1f..15f,
                steps = 13,
            )
            Text(
                "${stringRes("pref_flash_page_interval", "Flash every")}: " +
                    pluralRes("pref_pages", flashInterval, flashInterval),
                fontSize = 12.sp,
            )
            Slider(
                value = flashInterval.toFloat(),
                onValueChange = { v ->
                    onUpdateSettings {
                        it.copy(readerExtra = it.readerExtra.copy(readerFlashPageInterval = v.toInt()))
                    }
                },
                valueRange = 1f..10f,
                steps = 8,
            )
            Text(stringRes("pref_flash_with", "Flash with"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                flashColorEntries.forEach { (id, label) ->
                    FilterChip(
                        selected = settings.readerFlashColor == id,
                        onClick = {
                            onUpdateSettings { it.copy(readerExtra = it.readerExtra.copy(readerFlashColor = id)) }
                        },
                        label = { Text(label, fontSize = 11.sp) },
                    )
                }
            }
        }

        HorizontalDivider()

        Text(
            stringRes("desktop_tap_zone_mode", "Tap / click navigation zone"),
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TapZoneMode.entries.forEach { tz ->
                FilterChip(
                    selected = tapZoneMode == tz,
                    onClick = { onUpdateSettings { it.copy(readerTapZoneMode = tz.id) } },
                    label = { Text(tz.localizedLabel(strings), fontSize = 11.sp) },
                )
            }
        }
        ReaderSwitchRow(
            label = stringRes("pref_read_with_tapping_inverted", "Invert tap zones"),
            checked = settings.readerInvertTapZones,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerInvertTapZones = v) } },
        )

        Text(
            "${stringRes("desktop_auto_scroll_speed", "Auto-scroll speed")}: " +
                String.format(Locale.US, "%.1fx", autoScrollSpeed),
            fontSize = 12.sp,
        )
        Slider(
            value = autoScrollSpeed,
            onValueChange = { spd -> onUpdateSettings { it.copy(readerAutoScrollSpeed = spd) } },
            valueRange = 0.5f..10f,
        )
        ReaderSwitchRow(
            label = stringRes("pref_page_transitions", "Animate page transitions"),
            checked = settings.readerAnimateTransitions,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerAnimateTransitions = v) } },
        )
    }
}
