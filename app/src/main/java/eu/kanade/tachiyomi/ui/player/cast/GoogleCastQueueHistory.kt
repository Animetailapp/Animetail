package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaQueueItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Videos removed from the Google Cast receiver's queue, newest first. The receiver forgets them,
 * and the player and the cast controls each have their own CastManager, so they live here.
 */
object GoogleCastQueueHistory {
    private const val LIMIT = 20

    private val _removed = MutableStateFlow<List<MediaQueueItem>>(emptyList())
    val removed: StateFlow<List<MediaQueueItem>> = _removed.asStateFlow()

    private val _failedItemIds = MutableStateFlow<Set<Int>>(emptySet())

    /** Queue items the receiver couldn't play, even after the retries. */
    val failedItemIds: StateFlow<Set<Int>> = _failedItemIds.asStateFlow()

    fun markFailed(itemId: Int) = _failedItemIds.update { it + itemId }

    fun add(item: MediaQueueItem) = _removed.update { items ->
        (listOf(item) + items.filterNot { it.itemId == item.itemId }).take(LIMIT)
    }

    /** Takes [itemId] out of the history, returning it, to put it back in the queue. */
    fun take(itemId: Int): MediaQueueItem? {
        val item = _removed.value.firstOrNull { it.itemId == itemId } ?: return null
        _removed.update { items -> items - item }
        return item
    }

    fun clear() {
        _removed.value = emptyList()
        _failedItemIds.value = emptySet()
    }
}
