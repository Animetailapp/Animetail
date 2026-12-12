package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun CastTransportControls(
    state: DirectCastUiState,
    onPrevious: () -> Unit,
    onSeekBy: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val controllable = state.canControlPlayback
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportButton(
            Icons.Default.SkipPrevious,
            stringResource(TLMR.strings.cast_previous_video),
            state.hasPrevious,
        ) {
            onPrevious()
        }
        TransportButton(Icons.Default.Replay10, stringResource(TLMR.strings.cast_rewind_10s), controllable) {
            onSeekBy(-10)
        }
        PlayPauseButton(state = state, onClick = onTogglePlay)
        TransportButton(Icons.Default.Forward30, stringResource(TLMR.strings.cast_forward_30s), controllable) {
            onSeekBy(30)
        }
        TransportButton(Icons.Default.SkipNext, stringResource(TLMR.strings.cast_next_video), state.hasNext) {
            onNext()
        }
    }
}

@Composable
private fun TransportButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp)) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun PlayPauseButton(state: DirectCastUiState, onClick: () -> Unit) {
    val busy = state.status == CastPlaybackStatus.LOADING || state.status == CastPlaybackStatus.CONNECTING
    FilledIconButton(
        onClick = onClick,
        enabled = state.canPlay,
        modifier = Modifier.size(76.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Icon(
                imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(
                    if (state.isPlaying) TLMR.strings.cast_pause else TLMR.strings.cast_play,
                ),
                modifier = Modifier.size(40.dp),
            )
        }
    }
}
