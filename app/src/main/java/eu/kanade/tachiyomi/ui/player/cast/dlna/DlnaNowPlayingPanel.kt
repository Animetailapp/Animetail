package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastPlaybackOptions
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastSeekBar
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastStatusPill
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportControls
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastVolumeButton
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.NowPlayingArtwork
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.NowPlayingTitles
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.StopVideoButton
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.UpNextBanner
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Cover, titles, status and every playback control of the video on the TV. */
@Composable
internal fun DlnaNowPlayingPanel(
    state: DlnaPlayback.State,
    nextStartsInSeconds: Double?,
    playback: DlnaPlayback,
    modifier: Modifier = Modifier,
) {
    val media = state.media
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NowPlayingArtwork(imageUrl = media?.imageUrl, modifier = Modifier.widthIn(max = 170.dp).fillMaxWidth(0.4f))
        NowPlayingTitles(title = media?.title.orEmpty(), subtitle = media?.subtitle.orEmpty())
        CastStatusPill(status = state.playbackStatus)
        val next = state.queue.next
        if (next != null && nextStartsInSeconds != null) {
            UpNextBanner(
                title = next.media.displayName,
                startsInSeconds = nextStartsInSeconds,
                onPlayNow = playback::skipToNext,
            )
        }
        val livePosition by rememberLivePosition(state)
        CastSeekBar(
            positionSeconds = livePosition,
            durationSeconds = state.durationSeconds,
            enabled = state.controllable && state.durationSeconds > 0,
            onSeek = playback::seekTo,
        )
        CastTransportControls(
            state = state.transportState(),
            onPrevious = playback::skipToPrevious,
            onSeekBy = playback::seekBy,
            onTogglePlay = playback::togglePlayPause,
            onNext = playback::skipToNext,
        )
        CastPlaybackOptions(
            speed = 1f,
            enabled = false,
            onSpeedSelected = {},
            note = stringResource(TLMR.strings.cast_dlna_speed_unsupported),
        )
        DlnaActions(state, playback)
    }
}

@Composable
private fun DlnaActions(state: DlnaPlayback.State, playback: DlnaPlayback) {
    val actionModifier = Modifier.height(ACTION_HEIGHT)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.renderer?.volumeControl != null) {
            CastVolumeButton(
                volume = state.volume,
                muted = state.muted,
                deviceName = state.renderer.name,
                onVolumeChanged = playback::setVolume,
                onMuteChanged = playback::setMuted,
                modifier = actionModifier.weight(1f),
            )
        }
        StopVideoButton(
            enabled = state.canDisconnect,
            onClick = playback::disconnect,
            modifier = actionModifier.weight(1f),
        )
    }
}

private val ACTION_HEIGHT = 52.dp
