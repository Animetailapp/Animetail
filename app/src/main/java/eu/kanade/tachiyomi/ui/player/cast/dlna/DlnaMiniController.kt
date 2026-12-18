package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.player.cast.CastMiniBar
import mihon.app.di.appGraph

/** The mini player of the video on a DLNA renderer; tapping it opens the full controls. */
@Composable
internal fun DlnaMiniController(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val playback = remember(context) { context.appGraph.dlnaPlayback }
    val state by playback.state.collectAsState()
    val livePosition by rememberLivePosition(state)

    CastMiniBar(
        title = state.media?.title.orEmpty(),
        subtitle = state.media?.subtitle.orEmpty(),
        thumbnail = state.media?.imageUrl,
        isPlaying = state.isPlaying,
        positionSeconds = livePosition,
        durationSeconds = state.durationSeconds,
        onClick = { openDlnaControls(context) },
        onPrevious = playback::skipToPrevious,
        onSeekBack = { playback.seekBy(-SEEK_SECONDS) },
        onTogglePlay = playback::togglePlayPause,
        onSeekForward = { playback.seekBy(SEEK_SECONDS) },
        onNext = playback::skipToNext,
        modifier = modifier,
    )
}

private const val SEEK_SECONDS = 10
