package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import eu.kanade.tachiyomi.ui.player.CastManager
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

class CastSessionListener(
    private val castManager: CastManager,
) : SessionManagerListener<CastSession> {

    private var endingByUser: CastSession? = null

    override fun onSessionStarted(session: CastSession, sessionId: String) {
        castManager.startCastSpeedOver()
        castManager.onSessionConnected(session)
        castManager.handleQualitySelection()
    }

    override fun onSessionEnded(session: CastSession, error: Int) {
        logcat(LogPriority.INFO) { "Cast session ended (error $error)" }
        // A receiver that closes its app can report no error, but only a user's disconnect announces the end first.
        castManager.onSessionEnded(session, unexpected = error != 0 || endingByUser !== session)
        endingByUser = null
    }

    override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
        castManager.onSessionConnected(session)
        session.remoteMediaClient?.let { client ->
            if (client.mediaQueue.itemCount == 0) {
                castManager.handleQualitySelection()
            }
        }
    }

    override fun onSessionResumeFailed(session: CastSession, error: Int) {
        logcat(LogPriority.WARN) { "Cast session couldn't resume (error $error)" }
        castManager.onSessionEnded(session, unexpected = true)
    }

    override fun onSessionStarting(session: CastSession) {
        castManager.updateCastState(CastManager.CastState.CONNECTING)
    }

    override fun onSessionStartFailed(session: CastSession, error: Int) {
        castManager.onSessionStartFailed()
    }

    override fun onSessionEnding(session: CastSession) {
        endingByUser = session
    }

    override fun onSessionSuspended(session: CastSession, reason: Int) {
        logcat(LogPriority.INFO) { "Cast session suspended (reason $reason)" }
        castManager.onSessionSuspended(session)
    }

    override fun onSessionResuming(session: CastSession, sessionId: String) {
        castManager.updateCastState(CastManager.CastState.CONNECTING)
    }
}
