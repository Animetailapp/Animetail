package eu.kanade.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.stringRes

@Composable
fun DockedPlayerSheet(
    title: String,
    opacity: Int,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = (opacity.coerceIn(40, 100) / 100f)),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
        modifier = Modifier.width(370.dp).fillMaxHeight(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringRes("action_close", "Close"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
fun ShortcutRowItem(keys: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = description,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp),
        ) {
            Text(
                text = keys,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

fun buildPlayerShortcutsList(strings: DesktopStrings): List<Pair<String, String>> {
    val speedLabel = strings.getOrDefault("player_sheets_speed_slider_label", "Speed")
    val volLabel = strings.getOrDefault("pref_player_audio", "Volume")
    return listOf(
        "Space / K / Click" to
            "${strings.getOrDefault("action_play", "Play")} / ${strings.getOrDefault("action_pause", "Pause")}",
        "Double-click / F" to strings.getOrDefault("desktop_fullscreen", "Fullscreen"),
        "← / →" to "-5s / +5s",
        "J / L" to "-10s / +10s",
        ", / ." to "-1 / +1 frame",
        "S" to strings.getOrDefault("player_skip_action", "Skip %1\$s", "OP/ED"),
        "G" to strings.getOrDefault("desktop_ab_loop", "A-B Loop"),
        "↑ / ↓ / Wheel" to "$volLabel ±5%",
        "Ctrl + Wheel" to "Seek ±5s",
        "Shift + Wheel / [ ]" to "$speedLabel ±0.1x",
        "Backspace" to "$speedLabel 1.0x",
        "M" to strings.getOrDefault("player_sheets_tracks_off", "Mute"),
        "T" to strings.getOrDefault("desktop_always_on_top", "Always on top"),
        "P" to strings.getOrDefault("desktop_screenshot_preview", "Screenshot"),
        "H" to strings.getOrDefault("action_hide", "Hide bars"),
        "I" to strings.getOrDefault("desktop_mpv_stats", "MPV Stats"),
        "PgUp / PgDn" to
            "${strings.getOrDefault(
                "action_previous_episode",
                "Prev",
            )} / ${strings.getOrDefault("action_next_episode", "Next")}",
        "? / F1" to strings.getOrDefault("desktop_shortcuts", "Shortcuts"),
        "Esc" to strings.getOrDefault("action_close", "Close"),
    )
}
