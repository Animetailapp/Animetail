package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastQueueItem

/**
 * Pure JVM last-seen queue tracker matching Android's `GoogleCastLastSeenQueue`.
 */
class GoogleCastLastSeenQueue(
    private val fallbackItems: () -> List<CastQueueItem> = { emptyList() },
) {
    private var lastSeen: GoogleCastStoppedQueue.Stopped? = null

    fun see(items: List<CastQueueItem>, currentItemId: String?, positionMs: Long) {
        val effectiveItems = items.ifEmpty { fallbackItems() }
        val active = effectiveItems.firstOrNull { it.id == currentItemId } ?: effectiveItems.firstOrNull() ?: return
        lastSeen = GoogleCastStoppedQueue.Stopped(
            currentItem = active,
            positionMs = positionMs,
            items = effectiveItems,
            currentItemId = active.id,
        )
    }

    fun updatePosition(positionMs: Long) {
        lastSeen = lastSeen?.copy(positionMs = positionMs)
    }

    fun forDroppedSession(): GoogleCastStoppedQueue.Stopped? = lastSeen

    fun clear() {
        lastSeen = null
    }
}
