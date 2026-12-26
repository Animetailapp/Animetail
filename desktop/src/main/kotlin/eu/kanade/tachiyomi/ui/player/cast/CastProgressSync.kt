package eu.kanade.tachiyomi.ui.player.cast

import kotlin.math.abs

/**
 * Pure JVM cast progress sync throttle matching Android's `CastProgressSync`.
 */
class CastProgressSync(
    private val minIntervalMs: Long = 5_000L,
    private val minProgressDeltaMs: Long = 2_000L,
) {
    private var lastSyncWallMs: Long = 0L
    private var lastEpisodeId: Long = -1L
    private var lastPositionMs: Long = -1L

    fun shouldSync(
        episodeId: Long,
        positionMs: Long,
        nowWallMs: Long = System.currentTimeMillis(),
        force: Boolean = false,
    ): Boolean {
        if (episodeId <= 0L) return false
        if (force || episodeId != lastEpisodeId) {
            record(episodeId, positionMs, nowWallMs)
            return true
        }
        val elapsedOk = nowWallMs - lastSyncWallMs >= minIntervalMs
        val deltaOk = abs(positionMs - lastPositionMs) >= minProgressDeltaMs
        if (elapsedOk && deltaOk) {
            record(episodeId, positionMs, nowWallMs)
            return true
        }
        return false
    }

    private fun record(episodeId: Long, positionMs: Long, nowWallMs: Long) {
        lastEpisodeId = episodeId
        lastPositionMs = positionMs
        lastSyncWallMs = nowWallMs
    }

    fun reset() {
        lastSyncWallMs = 0L
        lastEpisodeId = -1L
        lastPositionMs = -1L
    }
}
