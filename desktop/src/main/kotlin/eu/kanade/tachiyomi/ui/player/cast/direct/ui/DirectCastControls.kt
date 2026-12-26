package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.CastPlaybackStatus

@Composable
fun DirectCastControls(
    state: DirectCastUiState,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onVolumeClick: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPlaying = state.status == CastPlaybackStatus.PLAYING
    val connected = state.status != CastPlaybackStatus.DISCONNECTED
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CastTransportControls(
                state = CastTransportState(
                    canControl = connected,
                    canPlay = connected,
                    isPlaying = isPlaying,
                    loading = state.status == CastPlaybackStatus.LOADING,
                    hasPrevious = state.queue.played.isNotEmpty(),
                    hasNext = state.queue.upcoming.isNotEmpty(),
                ),
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
            )
            CastVolumeButton(muted = state.muted, onClick = onVolumeClick)
        }
        CastPlaybackOptions(speed = state.speed, onSelectSpeed = onSelectSpeed)
    }
}
