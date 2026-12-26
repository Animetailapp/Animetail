package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.NowPlayingPanel

@Composable
fun DlnaNowPlayingPanel(
    state: DlnaPlayback.State,
    onSeek: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val livePos by rememberLivePosition(
        positionSeconds = state.positionSeconds,
        positionReadAtMs = state.positionReadAtMs,
        isPlaying = state.isPlaying,
        durationSeconds = state.durationSeconds,
    )
    NowPlayingPanel(
        title = state.media?.title ?: state.renderer?.name.orEmpty(),
        subtitle = state.media?.subtitle,
        imageUrl = state.media?.imageUrl,
        status = DlnaControlState.playbackStatus(
            busy = state.busy,
            hasMedia = state.media != null,
            transportState = state.transportState,
        ),
        positionSeconds = livePos,
        durationSeconds = state.durationSeconds,
        onSeek = onSeek,
        modifier = modifier,
    )
}
