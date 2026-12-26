package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastSessionManager

@Composable
fun CastMiniController(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by CastSessionManager.state.collectAsState()
    if (state.status == CastPlaybackStatus.DISCONNECTED || state.connectedDevice == null) return
    CastMiniBar(
        title = state.currentItem?.title ?: state.connectedDevice?.name.orEmpty(),
        isPlaying = state.status == CastPlaybackStatus.PLAYING,
        onTogglePlayPause = { CastSessionManager.togglePlayPause() },
        onClick = onOpen,
        modifier = modifier,
    )
}
