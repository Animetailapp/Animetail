package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.components.SubtitleSettings
import eu.kanade.tachiyomi.ui.player.cast.components.SubtitleSettingsDialog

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
    onShowQueue: () -> Unit = {},
    onMinimize: () -> Unit = {},
    onStopVideo: (() -> Unit)? = null,
) {
    var showSubtitleSettings by remember { mutableStateOf(false) }
    var subtitleSettings by remember { mutableStateOf(SubtitleSettings()) }

    Column(
        modifier = modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DirectCastTopBar(
            deviceName = state.deviceName,
            queueCount = state.queue.upcoming.size,
            onShowQueue = onShowQueue,
            onMinimize = onMinimize,
            onSubtitleSettings = { showSubtitleSettings = true },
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
        if (onStopVideo != null) {
            StopVideoButton(
                enabled = state.status != CastPlaybackStatus.DISCONNECTED &&
                    state.status != CastPlaybackStatus.NOTHING_LOADED,
                onClick = onStopVideo,
            )
        }
        val nextUp = state.queue.upcoming.firstOrNull()
        val remaining = (state.durationSeconds - state.positionSeconds).coerceAtLeast(0.0)
        if (nextUp != null && state.durationSeconds > 0.0 && remaining <= 60.0) {
            UpNextBanner(
                title = nextUp.episode,
                startsInSeconds = remaining,
                onPlayNow = onNext,
            )
        }
    }

    if (showSubtitleSettings) {
        SubtitleSettingsDialog(
            onDismissRequest = { showSubtitleSettings = false },
            initialSettings = subtitleSettings,
            onSettingsChanged = { subtitleSettings = it },
        )
    }
}
