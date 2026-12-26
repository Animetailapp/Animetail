package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.player.CastSessionManager
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.NowPlayingPanel

@Composable
fun GoogleCastNowPlaying(
    onSeek: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by CastSessionManager.state.collectAsState()
    NowPlayingPanel(
        title = state.currentItem?.title ?: state.connectedDevice?.name.orEmpty(),
        subtitle = state.currentItem?.subtitle,
        imageUrl = state.currentItem?.coverUrl,
        status = state.status,
        positionSeconds = state.positionSeconds,
        durationSeconds = state.durationSeconds,
        onSeek = onSeek,
        modifier = modifier,
    )
}
