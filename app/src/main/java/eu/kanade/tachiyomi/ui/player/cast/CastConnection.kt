package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import androidx.mediarouter.app.MediaRouteChooserDialog
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManager
import com.google.android.gms.cast.framework.SessionManagerListener
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/** Shared by every screen: each has its own cast manager, and all of them hear a replaced session end. */
val staleCastSessions = StaleCastSessions<CastSession>()

/**
 * Runs [onConnected] with the current cast session, first letting the user pick a device when
 * none is connected. Nothing happens if the picker is dismissed or the connection fails.
 *
 * @param context an activity context, the device picker is a dialog.
 */
fun castWhenConnected(context: Context, onConnected: (CastSession) -> Unit) {
    CastProgressSync.start(context)
    // Cast needs Google Play services, which some devices lack.
    val castContext = runCatching { CastContext.getSharedInstance(context) }.getOrNull() ?: return
    val sessionManager = castContext.sessionManager
    sessionManager.currentCastSession?.takeIf { it.isConnected }?.let {
        onConnected(it)
        return
    }
    val routeSelector = castContext.mergedSelector ?: return
    sessionManager.endStaleSession()

    val listener = SessionStartListener(sessionManager, onConnected)
    sessionManager.addSessionManagerListener(listener, CastSession::class.java)
    MediaRouteChooserDialog(context).apply {
        this.routeSelector = routeSelector
        // Picking a device dismisses the dialog; only backing out of it cancels.
        setOnCancelListener { listener.remove() }
    }.show()
}

/**
 * Ends a session that lost its device without the framework ending it, as when the phone slept
 * while casting: its route stays selected, so picking the device again did nothing until the user
 * disconnected by hand. The receiver keeps playing.
 */
fun SessionManager.endStaleSession() {
    val session = currentCastSession ?: return
    if (session.isConnected || session.isConnecting) return
    logcat(LogPriority.INFO) { "Ending a cast session that lost its device" }
    staleCastSessions.markEnding(session)
    endCurrentSession(false)
}

/** Whether a Google Cast device can be picked here: Play services work and a cast route selector exists. */
fun canPickCastDevice(context: Context): Boolean =
    runCatching { CastContext.getSharedInstance(context).mergedSelector }.getOrNull() != null

private class SessionStartListener(
    private val sessionManager: SessionManager,
    private val onConnected: (CastSession) -> Unit,
) : SessionManagerListener<CastSession> {

    fun remove() = sessionManager.removeSessionManagerListener(this, CastSession::class.java)

    override fun onSessionStarted(session: CastSession, sessionId: String) {
        remove()
        onConnected(session)
    }

    override fun onSessionStartFailed(session: CastSession, error: Int) = remove()

    override fun onSessionStarting(session: CastSession) = Unit
    override fun onSessionEnding(session: CastSession) = Unit
    override fun onSessionEnded(session: CastSession, error: Int) = Unit
    override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
    override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
        remove()
        onConnected(session)
    }
    override fun onSessionResumeFailed(session: CastSession, error: Int) = Unit
    override fun onSessionSuspended(session: CastSession, reason: Int) = Unit
}
