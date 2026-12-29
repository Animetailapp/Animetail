package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastSessionManager
import eu.kanade.tachiyomi.ui.player.cast.components.CastButton
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastVolumeSheet
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportControls
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportState
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastVolumeButton
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.NowPlayingPanel
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CastControlsScreen(
    onSeek: (Double) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by CastSessionManager.state.collectAsState()
    val connectedDirect by CastSessionManager.directCastController.connectedDevice.collectAsState()
    val isDlna = state.connectedDevice != null
    val isDirectCast = !isDlna && connectedDirect != null
    val connected = state.status != CastPlaybackStatus.DISCONNECTED || isDirectCast
    var showVolumeSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.connectedDevice?.let { device ->
            ConnectedCast(
                deviceName = device.name,
                mediaTitle = state.currentItem?.title,
                onDisconnect = { CastSessionManager.disconnect() },
            )
        }
        val rawTitle = state.currentItem?.title?.takeIf { it.isNotBlank() } ?: state.connectedDevice?.name.orEmpty()
        val displayTitle = rawTitle.split(" - ").let { parts ->
            if (parts.size == 2 && parts[0].trim() == parts[1].trim()) parts[0].trim() else rawTitle
        }
        val displaySubtitle = state.currentItem?.subtitle?.takeIf { it.isNotBlank() }
            ?: if (!connected) stringRes("cast_status_nothing_loaded", "Nothing is playing") else null
        NowPlayingPanel(
            title = displayTitle,
            subtitle = displaySubtitle,
            imageUrl = state.currentItem?.coverUrl,
            status = state.status,
            positionSeconds = state.positionSeconds,
            durationSeconds = state.durationSeconds,
            onSeek = onSeek,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CastButton(
                status = state.status,
                onClick = { if (connected) CastSessionManager.disconnect() },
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
            CastVolumeButton(
                muted = state.muted,
                onClick = { if (connected) showVolumeSheet = true },
            )
        }
        if (connected) {
            val activeSpeed = when {
                isDlna -> 1f
                isDirectCast -> CastSessionManager.directCastController.playbackSpeed.current
                else -> state.speed
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CastPlaybackSpeed.SPEEDS.forEach { speed ->
                    FilterChip(
                        selected = abs(activeSpeed - speed) < 0.01f,
                        enabled = !isDlna,
                        onClick = {
                            if (isDirectCast) {
                                CastSessionManager.directCastController.choosePlaybackSpeed(speed)
                            } else {
                                CastSessionManager.chooseSpeed(speed)
                            }
                        },
                        label = { Text("${speed}x") },
                    )
                }
            }
            if (isDlna) {
                Text(
                    text = stringRes(
                        "cast_dlna_speed_unsupported",
                        "Over DLNA the TV only plays at normal speed",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showVolumeSheet) {
        GoogleCastVolumeSheet(
            deviceName = state.connectedDevice?.name ?: "Cast",
            volume = state.volume,
            muted = state.muted,
            onVolumeChange = { CastSessionManager.setVolume(it) },
            onToggleMute = { CastSessionManager.toggleMute() },
            onDismiss = { showVolumeSheet = false },
        )
    }
}
