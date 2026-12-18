package eu.kanade.tachiyomi.ui.player.cast.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import mihon.app.di.appGraph

/** The backend a cast device is connected through. */
enum class ConnectedCast { NONE, GOOGLE_CAST, DIRECT, DLNA }

/** Follows the cast connection of every backend, without needing a [eu.kanade.tachiyomi.ui.player.CastManager]. */
@Composable
fun rememberConnectedCast(): ConnectedCast {
    val context = LocalContext.current
    val directState by remember { context.appGraph.directCastController.state }.collectAsState()
    if (directState?.phase == DirectCastState.Phase.CONNECTED) return ConnectedCast.DIRECT
    val dlnaState by remember { context.appGraph.dlnaPlayback.state }.collectAsState()
    if (dlnaState.renderer != null) return ConnectedCast.DLNA
    return if (rememberGoogleCastConnected(context)) ConnectedCast.GOOGLE_CAST else ConnectedCast.NONE
}

@Composable
private fun rememberGoogleCastConnected(context: Context): Boolean {
    // Cast needs Google Play services, which some devices lack.
    val sessionManager = remember { runCatching { CastContext.getSharedInstance(context).sessionManager }.getOrNull() }
        ?: return false
    var connected by remember { mutableStateOf(sessionManager.currentCastSession?.isConnected == true) }

    DisposableEffect(sessionManager) {
        val listener = object : SessionManagerListener<CastSession> {
            override fun onSessionStarted(session: CastSession, sessionId: String) {
                connected = true
            }
            override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
                connected = true
            }
            override fun onSessionEnded(session: CastSession, error: Int) {
                connected = sessionManager.currentCastSession?.let { it !== session && it.isConnected } == true
            }
            override fun onSessionSuspended(session: CastSession, reason: Int) {
                connected = false
            }
            override fun onSessionStarting(session: CastSession) = Unit
            override fun onSessionStartFailed(session: CastSession, error: Int) = Unit
            override fun onSessionEnding(session: CastSession) = Unit
            override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
            override fun onSessionResumeFailed(session: CastSession, error: Int) = Unit
        }
        sessionManager.addSessionManagerListener(listener, CastSession::class.java)
        connected = sessionManager.currentCastSession?.isConnected == true
        onDispose { sessionManager.removeSessionManagerListener(listener, CastSession::class.java) }
    }
    return connected
}
