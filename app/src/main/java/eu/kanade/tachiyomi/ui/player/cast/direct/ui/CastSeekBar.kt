package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The receiver's position with elapsed and remaining time. Dragging only seeks when released, so
 * the TV isn't flooded with seeks.
 */
@Composable
internal fun CastSeekBar(
    positionSeconds: Double,
    durationSeconds: Double,
    enabled: Boolean,
    onSeek: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragTarget by remember { mutableStateOf<Float?>(null) }
    val duration = durationSeconds.toFloat().coerceAtLeast(0f)
    val shown = dragTarget ?: positionSeconds.toFloat().coerceIn(0f, duration)
    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = shown,
            onValueChange = { dragTarget = it },
            onValueChangeFinished = {
                dragTarget?.let { onSeek(it.toDouble()) }
                dragTarget = null
            },
            valueRange = 0f..duration.coerceAtLeast(1f),
            enabled = enabled && duration > 0f,
        )
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            TimeLabel(formatCastTime(shown.toDouble()))
            Spacer(modifier = Modifier.weight(1f))
            TimeLabel(if (duration > 0f) "-" + formatCastTime((duration - shown).toDouble()) else "--:--")
        }
    }
}

@Composable
private fun TimeLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun formatCastTime(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0)
    val hours = total / 3600
    val minutes = total / 60 % 60
    val secs = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, secs) else "%d:%02d".format(minutes, secs)
}
