package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.components.SubtitleSettings
import eu.kanade.tachiyomi.ui.player.cast.components.SubtitleSettingsDialog
import kotlin.math.abs

private val CAST_SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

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
    onSeekBackward: (() -> Unit)? = null,
    onSeekForward: (() -> Unit)? = null,
    onVolumeChange: ((Float) -> Unit)? = null,
) {
    var showSubtitleSettings by remember { mutableStateOf(false) }
    var subtitleSettings by remember { mutableStateOf(SubtitleSettings()) }
    var showSpeedMenu by remember { mutableStateOf(false) }

    val isPlaying = state.status == CastPlaybackStatus.PLAYING
    val isLoading = state.status == CastPlaybackStatus.LOADING
    val connected = state.status != CastPlaybackStatus.DISCONNECTED
    val hasPrev = state.queue.played.isNotEmpty()
    val hasNext = state.queue.upcoming.isNotEmpty()

    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        NowPlayingPanel(
            title = state.mediaTitle,
            subtitle = state.mediaSubtitle,
            imageUrl = state.imageUrl,
            status = state.status,
            positionSeconds = state.positionSeconds,
            durationSeconds = state.durationSeconds,
            onSeek = onSeek,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            IconButton(onClick = onPrevious, enabled = connected && hasPrev) {
                Icon(
                    Icons.Default.SkipPrevious,
                    contentDescription = stringRes("action_previous_episode", "Previous"),
                )
            }
            if (onSeekBackward != null) {
                IconButton(onClick = onSeekBackward, enabled = connected && state.durationSeconds > 0.0) {
                    Icon(Icons.Default.Replay10, contentDescription = "-10s")
                }
            }
            FilledIconButton(
                onClick = onPlayPause,
                enabled = connected && !isLoading,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringRes(
                        if (isPlaying) "action_pause" else "action_play",
                        if (isPlaying) "Pause" else "Play",
                    ),
                    modifier = Modifier.size(28.dp),
                )
            }
            if (onSeekForward != null) {
                IconButton(onClick = onSeekForward, enabled = connected && state.durationSeconds > 0.0) {
                    Icon(Icons.Default.Forward10, contentDescription = "+10s")
                }
            }
            IconButton(onClick = onNext, enabled = connected && hasNext) {
                Icon(
                    Icons.Default.SkipNext,
                    contentDescription = stringRes("action_next_episode", "Next"),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CastVolumeButton(muted = state.muted, onClick = onVolumeClick)
            if (onVolumeChange != null) {
                Slider(
                    value = state.volume.coerceIn(0f, 1f),
                    onValueChange = onVolumeChange,
                    modifier = Modifier.weight(1f),
                )
            }
            Box {
                OutlinedButton(onClick = { showSpeedMenu = true }) {
                    val label = if (abs(state.speed - state.speed.toInt()) < 0.01f) {
                        "${state.speed.toInt()}x"
                    } else {
                        "${state.speed}x"
                    }
                    Text(label, fontSize = 12.sp)
                }
                DropdownMenu(
                    expanded = showSpeedMenu,
                    onDismissRequest = { showSpeedMenu = false },
                ) {
                    CAST_SPEED_OPTIONS.forEach { sp ->
                        DropdownMenuItem(
                            text = { Text("${sp}x") },
                            onClick = {
                                showSpeedMenu = false
                                onSelectSpeed(sp)
                            },
                        )
                    }
                }
            }
            if (onStopVideo != null) {
                FilledTonalIconButton(
                    onClick = onStopVideo,
                    enabled = connected && state.status != CastPlaybackStatus.NOTHING_LOADED,
                ) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = stringRes("action_stop", "Stop"),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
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
