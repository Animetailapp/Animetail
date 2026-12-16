package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.ui.player.CastManager.CastState
import java.util.Collections
import java.util.WeakHashMap

/**
 * Sessions ended only to connect to a device again. Their end callback can arrive while the new
 * connection is still starting or once it is up, and must not mark it as disconnected.
 */
class StaleCastSessions<S : Any> {
    // Every cast manager asks about the same session, so it can't be forgotten after the first one
    private val ending = Collections.newSetFromMap(WeakHashMap<S, Boolean>())

    fun markEnding(session: S) {
        ending += session
    }

    fun isEnding(session: S): Boolean = session in ending

    /**
     * Whether the end of [session] means casting stopped.
     *
     * @param state the cast state when the callback arrives. A stale session only gives way to a
     * connection in progress: if the device picker is still open, or was dismissed, casting did stop.
     * @param connected the session connected at that moment, if any.
     */
    fun endDisconnects(session: S, state: CastState, connected: S?): Boolean {
        if (connected != null && connected != session) return false
        return session !in ending || state != CastState.CONNECTING
    }
}
