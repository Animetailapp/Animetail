package eu.kanade.tachiyomi.ui.player.cast

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Orders the progress writes of the phone and the cast devices, which come from separate coroutines.
 *
 * A device's position is written after it stops, when the phone may already be playing the episode
 * from somewhere else. Each device write carries the [revision] its position was read at, and is
 * dropped once the phone has moved in that episode. One that was already running ends before the
 * phone's own write starts, so the phone's position stays.
 */
internal class EpisodeProgressWrites {

    private val mutex = Mutex()
    private val revisions = ConcurrentHashMap<Long, Long>()

    fun revision(episodeId: Long): Long = revisions[episodeId] ?: 0L

    /** The phone played or sought in [episodeId]: device positions read before are out of date. */
    fun onPhoneMoved(episodeId: Long) {
        revisions.merge(episodeId, 1L, Long::plus)
    }

    suspend fun fromPhone(write: suspend () -> Unit) = mutex.withLock { write() }

    /** @return false if the phone moved in [episodeId] after [revision], and nothing was written. */
    suspend fun fromDevice(episodeId: Long, revision: Long, write: suspend () -> Unit): Boolean = mutex.withLock {
        if (revision(episodeId) != revision) return@withLock false
        write()
        true
    }

    companion object {
        val shared = EpisodeProgressWrites()
    }
}
