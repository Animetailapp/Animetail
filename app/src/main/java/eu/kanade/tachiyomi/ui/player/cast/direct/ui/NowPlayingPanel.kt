package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
        NowPlayingArtwork(imageUrl = state.imageUrl, modifier = Modifier.widthIn(max = 170.dp).fillMaxWidth(0.4f))
        NowPlayingTitles(title = state.title, subtitle = state.subtitle)
        CastStatusPill(status = state.status)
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
            )
            StopVideoButton(
                enabled = state.canControlPlayback,
                onClick = onStopVideo,
                modifier = Modifier.weight(1f).height(ACTION_HEIGHT),
            )
        }
    }
}

@Composable
internal fun NowPlayingTitles(title: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = subtitle.ifEmpty { title },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val ACTION_HEIGHT = 52.dp
