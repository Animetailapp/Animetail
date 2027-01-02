package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.framework.CastContext
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.dlna.openDlnaControls
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import mihon.app.di.appGraph

/**
 * A cast whose device went away without the user disconnecting it, through any backend, as the controls
 * outside its own screen show it.
 *
 * @property connecting the device is being connected again.
 */
data class LostCast(
    val backend: ConnectedCast,
    val deviceName: String,
    val connecting: Boolean,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val positionSeconds: Double,
    val durationSeconds: Double,
)

/** The lost cast waiting for its device, or null while there is none or another device is connected. */
@Composable
fun rememberLostCast(): LostCast? {
    val context = LocalContext.current
    val lost by remember(context) { lostCastFlow(context) }.collectAsState(null)
    return lost.takeIf { rememberConnectedCast() == ConnectedCast.NONE }
}

internal fun lostCastFlow(context: Context): Flow<LostCast?> {
    val graph = context.appGraph
    val direct = graph.directCastController
    return combine(
        combine(direct.interrupted, direct.queue, direct.device) { interrupted, queue, connectingTo ->
            interrupted?.let {
                LostCast(
                    backend = ConnectedCast.DIRECT,
                    deviceName = (connectingTo ?: it.device).name,
                    connecting = connectingTo != null,
                    title = queue.current?.title.orEmpty(),
                    subtitle = queue.current?.subtitle.orEmpty(),
                    imageUrl = queue.current?.imageUrl,
                    positionSeconds = it.positionSeconds,
                    durationSeconds = it.durationSeconds ?: 0.0,
                )
            }
        },
        combine(
            GoogleCastStoppedQueue.lostDevice,
            GoogleCastStoppedQueue.stopped,
            GoogleCastReconnection.isRunning,
        ) { device, stopped, connecting ->
            if (device == null || stopped == null) return@combine null
            val metadata = stopped.media.metadata
            LostCast(
                backend = ConnectedCast.GOOGLE_CAST,
                deviceName = device.name,
                connecting = connecting,
                title = metadata?.getString(MediaMetadata.KEY_TITLE).orEmpty(),
                subtitle = metadata?.getString(MediaMetadata.KEY_SUBTITLE).orEmpty(),
                imageUrl = metadata?.images?.firstOrNull()?.url?.toString(),
                positionSeconds = stopped.positionMs / 1000.0,
                durationSeconds = stopped.media.streamDuration.coerceAtLeast(0) / 1000.0,
            )
        },
        graph.dlnaPlayback.lostCast,
    ) { directCast, googleCast, dlnaCast -> directCast ?: googleCast ?: dlnaCast }
}

/** Connects to the lost device again, or to where it is now, and continues its video. */
fun LostCast.reconnect(context: Context) = when (backend) {
    ConnectedCast.DIRECT -> context.appGraph.directCastController.reconnect()
    ConnectedCast.DLNA -> context.appGraph.dlnaPlayback.reconnect()
    ConnectedCast.GOOGLE_CAST -> GoogleCastReconnection.start(context)
    ConnectedCast.NONE -> Unit
}

/** Gives the lost video and its queue up. */
fun LostCast.close(context: Context) = when (backend) {
    ConnectedCast.DIRECT -> context.appGraph.directCastController.endSession()
    ConnectedCast.DLNA -> context.appGraph.dlnaPlayback.disconnect()
    ConnectedCast.GOOGLE_CAST -> closeLostGoogleCast(context)
    ConnectedCast.NONE -> Unit
}

fun LostCast.openControls(context: Context) = when (backend) {
    ConnectedCast.DLNA -> openDlnaControls(context)
    else -> openCastControls(context, direct = backend == ConnectedCast.DIRECT)
}

internal fun closeLostGoogleCast(context: Context) {
    GoogleCastReconnection.cancel()
    clearGoogleCastQueue()
    // A suspended session would otherwise come back by itself.
    runCatching { CastContext.getSharedInstance(context).sessionManager }.getOrNull()
        ?.takeIf { it.currentCastSession != null }
        ?.endCurrentSession(true)
    CastVideoUrl.stop(context)
}
