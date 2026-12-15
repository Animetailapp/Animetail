package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.ui.player.CastManager.CastState

/**
 * Sessions ended only to connect to a device again. Their end callback arrives while the new
 * connection is still starting, and must not mark it as disconnected.
 */
class StaleCastSessions<S : Any> {
    private val ending = mutableSetOf<S>()

    fun markEnding(session: S) {
        ending += session
    }

    /** Whether the end of [session] means casting stopped, given the cast [state] at that moment. */
    fun endDisconnects(session: S, state: CastState): Boolean {
        val stale = ending.remove(session)
        return !stale || state != CastState.CONNECTING
    }
}
