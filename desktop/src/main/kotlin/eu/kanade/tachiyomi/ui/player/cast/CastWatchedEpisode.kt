package eu.kanade.tachiyomi.ui.player.cast

/**
 * Pure JVM watched-episode evaluator and persistence hook matching Android's `CastWatchedEpisode`.
 */
class CastWatchedEpisode(
    private val progressThreshold: () -> Float = { 0.85f },
    private val onPersist: suspend (episodeId: Long, seen: Boolean, progressMs: Long, durationMs: Long) -> Unit,
) {
    suspend fun save(
        episodeId: Long,
        progressMs: Long,
        durationMs: Long,
        finished: Boolean = false,
    ): Boolean {
        if (episodeId <= 0L) return false
        val threshold = progressThreshold().coerceIn(0.1f, 1.0f)
        val seen = finished || (durationMs > 0L && progressMs >= durationMs * threshold)
        val savedProgress = if (finished && durationMs > 0L) durationMs else progressMs.coerceAtLeast(0L)
        onPersist(episodeId, seen, savedProgress, durationMs.coerceAtLeast(0L))
        return seen
    }
}
