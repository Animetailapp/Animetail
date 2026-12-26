package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastSessionManager
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportControls
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportState
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.NowPlayingPanel

@Composable
fun CastControlsScreen(
    onSeek: (Double) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by CastSessionManager.state.collectAsState()
    val connected = state.status != CastPlaybackStatus.DISCONNECTED
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        state.connectedDevice?.let { device ->
            ConnectedCast(
                deviceName = device.name,
                mediaTitle = state.currentItem?.title,
                onDisconnect = { CastSessionManager.disconnect() },
            )
        }
        NowPlayingPanel(
            title = state.currentItem?.title ?: state.connectedDevice?.name.orEmpty(),
            subtitle = state.currentItem?.subtitle,
            imageUrl = state.currentItem?.coverUrl,
            status = state.status,
            positionSeconds = state.positionSeconds,
            durationSeconds = state.durationSeconds,
            onSeek = onSeek,
        )
        CastTransportControls(
            state = CastTransportState(
                canControl = connected,
                canPlay = connected,
                isPlaying = state.status == CastPlaybackStatus.PLAYING,
                loading = state.status == CastPlaybackStatus.LOADING,
                hasPrevious = state.currentIndex > 0,
                hasNext = state.currentIndex in 0 until state.queue.lastIndex,
            ),
            onPrevious = { CastSessionManager.previous() },
            onPlayPause = { CastSessionManager.togglePlayPause() },
            onNext = { CastSessionManager.next() },
        )
    }
}
