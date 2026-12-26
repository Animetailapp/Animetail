package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastPlaybackStatus
import java.util.Collections
import java.util.WeakHashMap

/**
 * 1:1 desktop port of Android's `StaleCastSessions`.
 */
class StaleCastSessions<S : Any> {
    private val ending = Collections.newSetFromMap(WeakHashMap<S, Boolean>())

    fun markEnding(session: S) {
        ending += session
    }

    fun isEnding(session: S): Boolean = session in ending

    fun endDisconnects(session: S, state: CastPlaybackStatus, connected: S?): Boolean {
        if (connected != null && connected != session) return false
        return session !in ending || state != CastPlaybackStatus.CONNECTING
    }
}
