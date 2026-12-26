package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

data class CastTransportState(
    val canControl: Boolean = false,
    val canPlay: Boolean = false,
    val isPlaying: Boolean = false,
    val loading: Boolean = false,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
)

@Composable
fun CastTransportControls(
    state: CastTransportState,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconButton(onClick = onPrevious, enabled = state.canControl && state.hasPrevious) {
            Icon(Icons.Default.SkipPrevious, contentDescription = stringRes("action_previous_episode", "Previous"))
        }
        FilledIconButton(
            onClick = onPlayPause,
            enabled = state.canPlay && !state.loading,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringRes(
                    if (state.isPlaying) "action_pause" else "action_play",
                    if (state.isPlaying) "Pause" else "Play",
                ),
            )
        }
        IconButton(onClick = onNext, enabled = state.canControl && state.hasNext) {
            Icon(Icons.Default.SkipNext, contentDescription = stringRes("action_next_episode", "Next"))
        }
    }
}
