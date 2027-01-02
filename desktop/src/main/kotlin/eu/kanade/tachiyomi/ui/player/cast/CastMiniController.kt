package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.ui.components.formatDuration

@Composable
fun CastMiniController(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by CastSessionManager.state.collectAsState()
    val directDevice by CastSessionManager.directCastController.connectedDevice.collectAsState()
    val directState by CastSessionManager.directCastController.sessionState.collectAsState()
    if (state.connectedDevice == null && directDevice == null) return
    val deviceName = directDevice?.name ?: state.connectedDevice?.name.orEmpty()
    val currentTitle = state.currentItem?.title
    val pos = state.positionSeconds.coerceAtLeast(0.0)
    val dur = state.durationSeconds.coerceAtLeast(0.0)
    val subtitle = buildString {
        if (currentTitle != null) {
            append(deviceName)
        } else {
            append(stringRes("desktop_cast_connected", "Conectado"))
        }
        if (dur > 0.0) {
            if (isNotEmpty()) append(" · ")
            append(formatDuration(pos.toLong()))
            append(" / ")
            append(formatDuration(dur.toLong()))
        }
    }
    CastMiniBar(
        title = currentTitle ?: deviceName,
        subtitle = subtitle,
        imageUrl = directState?.media?.imageUrl ?: state.currentItem?.coverUrl,
        progress = if (dur > 0.0) (pos / dur).toFloat().coerceIn(0f, 1f) else 0f,
        isPlaying = directState?.isPlaying ?: (state.status == CastPlaybackStatus.PLAYING),
        onTogglePlayPause = { CastSessionManager.togglePlayPause() },
        onSeekBackward = { CastSessionManager.seekTo((state.positionSeconds - 10.0).coerceAtLeast(0.0)) },
        onSeekForward = { CastSessionManager.seekTo(state.positionSeconds + 10.0) },
        onStop = { CastSessionManager.disconnect() },
        onClick = onOpen,
        modifier = modifier,
    )
}
