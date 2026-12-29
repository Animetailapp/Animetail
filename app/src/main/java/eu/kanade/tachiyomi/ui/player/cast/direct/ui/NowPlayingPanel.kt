package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Cover, titles, status and every playback control of the video on the TV. */
@Composable
internal fun NowPlayingPanel(
    controls: DirectCastControls,
    onStopVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = controls.uiState
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NowPlayingHeader(
            imageUrl = state.imageUrl,
            title = state.title,
            subtitle = state.subtitle,
            status = state.status,
        )
        val next = state.upcoming.firstOrNull()
        val startsIn = state.nextStartsInSeconds
        if (next != null && startsIn != null) {
            UpNextBanner(
                title = next.subtitle ?: next.title.orEmpty(),
                startsInSeconds = startsIn,
                onPlayNow = controls::skipToNext,
            )
        }
        CastSeekBar(
            positionSeconds = state.positionSeconds,
            durationSeconds = state.durationSeconds,
            enabled = state.canControlPlayback,
            onSeek = controls::seekTo,
        )
        CastTransportControls(
            state = state.transportState(),
            onPrevious = controls::skipToPrevious,
            onSeekBy = controls::seekBy,
            onTogglePlay = controls::togglePlayPause,
            onNext = controls::skipToNext,
        )
        CastPlaybackOptions(
            speed = state.playbackSpeed,
            enabled = state.canControlPlayback,
            onSpeedSelected = controls::setPlaybackSpeed,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CastVolumeButton(
                volume = state.volume,
                muted = state.muted,
                deviceName = state.deviceName,
                onVolumeChanged = controls::setVolume,
                onMuteChanged = controls::setMuted,
                modifier = Modifier.weight(1f).height(ACTION_HEIGHT),
                enabled = !state.isDisconnected,
            )
            StopVideoButton(
                enabled = state.canControlPlayback,
                onClick = onStopVideo,
                modifier = Modifier.weight(1f).height(ACTION_HEIGHT),
            )
        }
    }
}

private val ACTION_HEIGHT = 52.dp
