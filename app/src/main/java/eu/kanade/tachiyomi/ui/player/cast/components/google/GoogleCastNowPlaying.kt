package eu.kanade.tachiyomi.ui.player.cast.components.google

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.media.RemoteMediaClient

/** What the connected Google Cast device is playing, as the sheet shows it. */
internal data class GoogleCastNowPlaying(
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val isPlaying: Boolean,
)

/**
 * Follows the media of the current Google Cast session while [connected]. Null when nothing is loaded.
 *
 * @return the media and a toggle for play and pause.
 */
@Composable
internal fun rememberGoogleCastNowPlaying(connected: Boolean): Pair<GoogleCastNowPlaying?, () -> Unit> {
    val context = LocalContext.current
    var nowPlaying by remember { mutableStateOf<GoogleCastNowPlaying?>(null) }
    var client by remember { mutableStateOf<RemoteMediaClient?>(null) }

    DisposableEffect(connected) {
        val sessionClient = if (connected) remoteMediaClient(context) else null
        client = sessionClient
        val callback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                nowPlaying = sessionClient?.let(::nowPlayingOf)
            }
        }
        sessionClient?.registerCallback(callback)
        callback.onStatusUpdated()
        onDispose { sessionClient?.unregisterCallback(callback) }
    }

    val togglePlayback = {
        client?.let { if (it.isPlaying) it.pause() else it.play() }
        Unit
    }
    return nowPlaying to togglePlayback
}

private fun remoteMediaClient(context: Context): RemoteMediaClient? =
    runCatching { CastContext.getSharedInstance(context).sessionManager.currentCastSession?.remoteMediaClient }
        .getOrNull()

private fun nowPlayingOf(client: RemoteMediaClient): GoogleCastNowPlaying? {
    val metadata = client.mediaInfo?.metadata ?: return null
    return GoogleCastNowPlaying(
        title = metadata.getString(MediaMetadata.KEY_TITLE).orEmpty(),
        subtitle = metadata.getString(MediaMetadata.KEY_SUBTITLE).orEmpty(),
        imageUrl = metadata.images.firstOrNull()?.url?.toString(),
        isPlaying = client.isPlaying,
    )
}
