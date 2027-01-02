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
    val directDevice by CastSessionManager.directCastController.connectedDevice.collectAsState()
    val directState by CastSessionManager.directCastController.sessionState.collectAsState()
    if (state.connectedDevice == null && directDevice == null) return
    CastMiniBar(
        title = state.currentItem?.title ?: directDevice?.name ?: state.connectedDevice?.name.orEmpty(),
        isPlaying = directState?.isPlaying ?: (state.status == CastPlaybackStatus.PLAYING),
        onTogglePlayPause = { CastSessionManager.togglePlayPause() },
        onClick = onOpen,
        modifier = modifier,
    )
}
