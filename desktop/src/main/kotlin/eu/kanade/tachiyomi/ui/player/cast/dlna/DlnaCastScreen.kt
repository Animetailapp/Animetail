package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportControls
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportState
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.StopVideoButton

@Composable
fun DlnaCastScreen(
    state: DlnaPlayback.State,
    onSeek: (Double) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
    onShowQueue: () -> Unit = {},
    onMinimize: () -> Unit = {},
    onStopVideo: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.renderer?.let { renderer ->
            DlnaCastTopBar(
                deviceName = renderer.name,
                queueCount = state.queue.upcoming.size,
                onShowQueue = onShowQueue,
                onMinimize = onMinimize,
                onDisconnect = onDisconnect,
            )
        }
        DlnaNowPlayingPanel(state = state, onSeek = onSeek)
        CastTransportControls(
            state = CastTransportState(
                canControl = state.renderer != null && !state.busy,
                canPlay = state.renderer != null && state.media != null && !state.busy,
                isPlaying = state.isPlaying,
                loading = state.busy,
                hasPrevious = state.queue.hasPrevious,
                hasNext = state.queue.next != null,
            ),
            onPrevious = onPrevious,
            onPlayPause = onPlayPause,
            onNext = onNext,
        )
        if (onStopVideo != null) {
            StopVideoButton(
                enabled = state.renderer != null && state.media != null && !state.busy,
                onClick = onStopVideo,
            )
        }
    }
}
