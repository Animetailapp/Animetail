package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast

@Composable
fun DirectCastScreen(
    state: DirectCastUiState,
    onSeek: (Double) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onVolumeClick: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ConnectedCast(
            deviceName = state.deviceName,
            mediaTitle = state.mediaTitle,
            onDisconnect = onDisconnect,
        )
        NowPlayingPanel(
            title = state.mediaTitle,
            subtitle = state.mediaSubtitle,
            imageUrl = state.imageUrl,
            status = state.status,
            positionSeconds = state.positionSeconds,
            durationSeconds = state.durationSeconds,
            onSeek = onSeek,
        )
        DirectCastControls(
            state = state,
            onPrevious = onPrevious,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onVolumeClick = onVolumeClick,
            onSelectSpeed = onSelectSpeed,
        )
    }
}
