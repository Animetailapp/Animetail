package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastQueueItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 1:1 desktop port of Android's `GoogleCastQueueHistory`.
 */
object GoogleCastQueueHistory {
    private const val LIMIT = 20

    private val _removed = MutableStateFlow<List<CastQueueItem>>(emptyList())
    val removed: StateFlow<List<CastQueueItem>> = _removed.asStateFlow()

    private val _failedItemIds = MutableStateFlow<Set<String>>(emptySet())
    val failedItemIds: StateFlow<Set<String>> = _failedItemIds.asStateFlow()

    fun markFailed(itemId: String) = _failedItemIds.update { it + itemId }

    fun add(item: CastQueueItem) = _removed.update { items ->
        (listOf(item) + items.filterNot { it.id == item.id }).take(LIMIT)
    }

    fun take(itemId: String): CastQueueItem? {
        val item = _removed.value.firstOrNull { it.id == itemId } ?: return null
        _removed.update { items -> items - item }
        return item
    }

    fun clear() {
        _removed.value = emptyList()
        _failedItemIds.value = emptySet()
    }
}
