package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.ui.player.controls.components.PlaybackSpeedDropdown
import eu.kanade.tachiyomi.ui.player.controls.speedForSwipe
import java.util.Locale
import kotlin.math.abs

fun stepPlaybackSpeedForSwipe(startSpeed: Float, dragDistancePx: Float, stepWidthPx: Float): Float =
    speedForSwipe(startSpeed, dragDistancePx, stepWidthPx)

/**
 * 1:1 desktop port of Android's `PlaybackSpeedSheet` content.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaybackSpeedSheetContent(
    speed: Double,
    options: List<Double>,
    onSpeedChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${stringRes(
                    "player_sheets_speed_slider_label",
                    "Speed",
                )}: ${String.format(Locale.US, "%.2f", speed)}x",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            PlaybackSpeedDropdown(
                currentSpeed = speed,
                speeds = options,
                onSelectSpeed = onSpeedChange,
            )
        }
        Slider(
            value = speed.toFloat().coerceIn(0.25f, 3.0f),
            onValueChange = { onSpeedChange(it.toDouble()) },
            valueRange = 0.25f..3.0f,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { sp ->
                FilterChip(
                    selected = abs(speed - sp) < 0.02,
                    onClick = { onSpeedChange(sp) },
                    label = { Text("${sp}x") },
                )
            }
        }
    }
}
