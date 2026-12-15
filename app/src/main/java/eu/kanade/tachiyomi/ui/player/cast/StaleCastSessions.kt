package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.ui.player.CastManager.CastState

/**
 * Sessions ended only to connect to a device again. Their end callback can arrive while the new
 * connection is still starting or once it is up, and must not mark it as disconnected.
 */
class StaleCastSessions<S : Any> {
    private val ending = mutableSetOf<S>()

    fun markEnding(session: S) {
        ending += session
    }

    /**
     * Whether the end of [session] means casting stopped.
     *
     * @param state the cast state when the callback arrives.
     * @param connected the session connected at that moment. Every screen has its own cast manager
     * and only one marked the session as ending, so the others tell a replaced one by this.
     */
    fun endDisconnects(session: S, state: CastState, connected: S?): Boolean {
        val stale = ending.remove(session)
        if (connected != null && connected != session) return false
        return !stale || state == CastState.DISCONNECTED
    }
}
