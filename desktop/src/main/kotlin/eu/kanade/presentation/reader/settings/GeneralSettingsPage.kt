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
import com.animetail.desktop.i18n.DesktopStrings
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

        HorizontalDivider()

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
        ReaderSwitchRow(
            label = stringRes("pref_show_page_number", "Show page number"),
            checked = settings.readerShowPageNumber,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerShowPageNumber = v) } },
        )
        ReaderSwitchRow(
            label = stringRes("pref_always_show_chapter_transition", "Always show chapter transition"),
            checked = settings.readerShowTransitions,
            onCheckedChange = { v -> onUpdateSettings { it.copy(readerShowTransitions = v) } },
        )
    }
}
