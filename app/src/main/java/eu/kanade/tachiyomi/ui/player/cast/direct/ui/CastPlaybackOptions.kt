package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import eu.kanade.tachiyomi.ui.player.cast.components.volume.CastVolumeSheet
import eu.kanade.tachiyomi.ui.player.cast.components.volume.volumeIcon
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Speed for this and the following videos.
 *
 * @param note explains why the speeds can't be used, shown under the options.
 */
@Composable
internal fun CastPlaybackOptions(
    speed: Float,
    enabled: Boolean,
    onSpeedSelected: (Float) -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    SpeedSelector(speed, enabled, onSpeedSelected, note, modifier)
}

@Composable
private fun SpeedSelector(
    speed: Float,
    enabled: Boolean,
    onSpeedSelected: (Float) -> Unit,
    note: String?,
    modifier: Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(TLMR.strings.cast_speed), style = MaterialTheme.typography.titleSmall)
        }
        // Starts at the chosen speed, which is often past the chips that fit on screen.
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = CastPlaybackSpeed.SPEEDS.indexOfFirst { abs(it - speed) < 0.01f }
                .coerceAtLeast(0),
        )
        LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CastPlaybackSpeed.SPEEDS) { option ->
                FilterChip(
                    selected = abs(option - speed) < 0.01f,
                    onClick = { onSpeedSelected(option) },
                    enabled = enabled,
                    label = { Text(formatSpeed(option)) },
                )
            }
        }
        if (note != null) {
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed.toString().trimEnd('0')}x"
