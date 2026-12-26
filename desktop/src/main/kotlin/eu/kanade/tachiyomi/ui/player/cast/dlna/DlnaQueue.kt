package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * Pure JVM DLNA media metadata for [DlnaQueue].
 */
data class DlnaMedia(
    val title: String,
    val subtitle: String = "",
    val url: String = "",
    val imageUrl: String? = null,
)

/**
 * An episode of the DLNA queue.
 */
data class DlnaQueueItem(
    val media: DlnaMedia,
    val episodeId: Long? = null,
    val sourceId: Long? = null,
    val id: Int = 0,
)

/**
 * 1:1 desktop port of Android's immutable `DlnaQueue`.
 */
data class DlnaQueue(
    val items: List<DlnaQueueItem> = emptyList(),
    val currentIndex: Int = -1,
    val removed: List<DlnaQueueItem> = emptyList(),
    val failedIds: Set<Int> = emptySet(),
    val nextId: Int = 1,
) {
    val current: DlnaQueueItem? get() = items.getOrNull(currentIndex)
    val upcoming: List<DlnaQueueItem> get() = items.drop(currentIndex + 1)
    val next: DlnaQueueItem? get() = upcoming.firstOrNull { it.id !in failedIds }
    val hasPrevious: Boolean get() = currentIndex > 0

    fun append(item: DlnaQueueItem): DlnaQueue =
        copy(items = items + item.copy(id = nextId), nextId = nextId + 1)

    fun playNow(item: DlnaQueueItem): DlnaQueue {
        val placed = item.copy(id = nextId)
        val updated = if (current == null) {
            listOf(placed) + items
        } else {
            items.toMutableList().apply { set(currentIndex, placed) }
        }
        return copy(items = updated, currentIndex = updated.indexOf(placed), nextId = nextId + 1)
    }

    fun advance(): DlnaQueue = next?.let { jumpTo(it.id) } ?: this

    fun previous(): DlnaQueue = if (hasPrevious) copy(currentIndex = currentIndex - 1) else this

    fun jumpTo(id: Int): DlnaQueue {
        val index = items.indexOfFirst { it.id == id }
        return if (index >= 0) copy(currentIndex = index) else this
    }

    fun markFailed(id: Int): DlnaQueue = copy(failedIds = failedIds + id)

    fun remove(id: Int): DlnaQueue {
        val index = items.indexOfFirst { it.id == id }
        if (index <= currentIndex) return this
        return copy(
            items = items.filterIndexed { i, _ -> i != index },
            removed = listOf(items[index]) + removed,
        )
    }

    fun move(id: Int, index: Int): DlnaQueue {
        val moved = items.firstOrNull { it.id == id } ?: return this
        val reordered = items.filterNot { it.id == id }.toMutableList()
            .apply { add(index.coerceIn(0, size), moved) }
        return copy(
            items = reordered,
            currentIndex = reordered.indexOfFirst { it.id == current?.id },
        )
    }

    fun forget(id: Int): DlnaQueue {
        val index = items.indexOfFirst { it.id == id }
        if (index < 0) return copy(removed = removed.filterNot { it.id == id })
        if (index >= currentIndex) return this
        return copy(
            items = items.filterIndexed { i, _ -> i != index },
            currentIndex = currentIndex - 1,
        )
    }

    fun requeue(id: Int): DlnaQueue = items.firstOrNull { it.id == id }?.let(::append) ?: this

    fun restore(id: Int): DlnaQueue {
        val item = removed.firstOrNull { it.id == id } ?: return this
        return copy(removed = removed.filterNot { it.id == id }).append(item)
    }

    fun playRemoved(id: Int): DlnaQueue {
        val item = removed.firstOrNull { it.id == id } ?: return this
        val position = currentIndex + 1
        val updated = items.toMutableList().apply { add(position, item) }
        return copy(
            items = updated,
            currentIndex = position,
            removed = removed.filterNot { it.id == id },
        )
    }
}
