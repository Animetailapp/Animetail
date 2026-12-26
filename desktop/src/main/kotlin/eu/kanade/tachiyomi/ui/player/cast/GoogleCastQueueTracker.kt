package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastQueueItem
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure JVM queue metadata cache matching Android's `GoogleCastQueueTracker`.
 */
object GoogleCastQueueTracker {
    private val itemsById = ConcurrentHashMap<String, CastQueueItem>()

    @Volatile
    var currentItemId: String? = null
        private set

    fun update(items: List<CastQueueItem>, currentId: String?) {
        itemsById.clear()
        items.forEach { itemsById[it.id] = it }
        currentItemId = currentId
    }

    fun itemOf(itemId: String): CastQueueItem? = itemsById[itemId]

    fun items(): List<CastQueueItem> = itemsById.values.toList()

    fun clear() {
        itemsById.clear()
        currentItemId = null
    }
}
