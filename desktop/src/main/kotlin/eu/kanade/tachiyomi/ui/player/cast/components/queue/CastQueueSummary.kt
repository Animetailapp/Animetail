package eu.kanade.tachiyomi.ui.player.cast.components.queue

/**
 * Compact summary metrics derived from a [CastQueueSnapshot].
 */
data class CastQueueSummary(
    val playedCount: Int,
    val hasCurrent: Boolean,
    val upcomingCount: Int,
    val removedCount: Int,
    val failedCount: Int,
) {
    val totalActive: Int get() = playedCount + (if (hasCurrent) 1 else 0) + upcomingCount
}

fun CastQueueSnapshot.toSummary(): CastQueueSummary = CastQueueSummary(
    playedCount = played.size,
    hasCurrent = current != null,
    upcomingCount = upcoming.size,
    removedCount = removed.size,
    failedCount = allActiveEntries().count { it.failed },
)
