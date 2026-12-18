package eu.kanade.tachiyomi.ui.player.cast.dlna

import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntry
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot

/**
 * An episode of the DLNA queue. Its link is resolved only when it is about to play, because
 * hoster links expire. [id] is assigned by the queue.
 */
internal data class DlnaQueueItem(
    val media: DlnaMedia,
    val episodeId: Long? = null,
    val sourceId: Long? = null,
    val id: Int = 0,
)

/**
 * The episodes the app sends to a DLNA renderer one after another. AVTransport only knows the
 * video that plays and at most the one after it, so the order lives here. Immutable: every change
 * returns a new queue.
 *
 * @property currentIndex position of the video on the TV in [items], or -1 when none is.
 * @property removed upcoming videos taken out of the queue, newest first.
 * @property failedIds videos that couldn't be played; the queue skips them.
 */
internal data class DlnaQueue(
    val items: List<DlnaQueueItem> = emptyList(),
    val currentIndex: Int = -1,
    val removed: List<DlnaQueueItem> = emptyList(),
    val failedIds: Set<Int> = emptySet(),
    val nextId: Int = 1,
) {
    val current: DlnaQueueItem? get() = items.getOrNull(currentIndex)

    val upcoming: List<DlnaQueueItem> get() = items.drop(currentIndex + 1)

    /** The video that follows the current one, skipping those that failed. */
    val next: DlnaQueueItem? get() = upcoming.firstOrNull { it.id !in failedIds }

    val hasPrevious: Boolean get() = currentIndex > 0

    /** Appends [item] at the end of the queue. */
    fun append(item: DlnaQueueItem): DlnaQueue = copy(items = items + item.withId(nextId), nextId = nextId + 1)

    /** Puts [item] in place of the current video, keeping the rest; with none current, it goes first. */
    fun playNow(item: DlnaQueueItem): DlnaQueue {
        val placed = item.withId(nextId)
        val updated = if (current == null) {
            listOf(placed) + items
        } else {
            items.toMutableList().apply { set(currentIndex, placed) }
        }
        return copy(items = updated, currentIndex = updated.indexOf(placed), nextId = nextId + 1)
    }

    /** Moves on to the next video that didn't fail. */
    fun advance(): DlnaQueue = next?.let { jumpTo(it.id) } ?: this

    fun previous(): DlnaQueue = if (hasPrevious) copy(currentIndex = currentIndex - 1) else this

    fun jumpTo(id: Int): DlnaQueue {
        val index = items.indexOfFirst { it.id == id }
        return if (index >= 0) copy(currentIndex = index) else this
    }

    fun markFailed(id: Int): DlnaQueue = copy(failedIds = failedIds + id)

    /** Takes an upcoming video out of the queue. */
    fun remove(id: Int): DlnaQueue {
        val index = items.indexOfFirst { it.id == id }
        if (index <= currentIndex) return this
        return copy(items = items.filterIndexed { i, _ -> i != index }, removed = listOf(items[index]) + removed)
    }

    /** Moves [id] to [index] of the whole queue; the current video stays current. */
    fun move(id: Int, index: Int): DlnaQueue {
        val moved = items.firstOrNull { it.id == id } ?: return this
        val reordered = items.filterNot { it.id == id }.toMutableList()
            .apply { add(index.coerceIn(0, size), moved) }
        return copy(items = reordered, currentIndex = reordered.indexOfFirst { it.id == current?.id })
    }

    /** Deletes a played or removed video from the history. */
    fun forget(id: Int): DlnaQueue {
        val index = items.indexOfFirst { it.id == id }
        if (index < 0) return copy(removed = removed.filterNot { it.id == id })
        if (index >= currentIndex) return this
        return copy(items = items.filterIndexed { i, _ -> i != index }, currentIndex = currentIndex - 1)
    }

    /** Appends a copy of a played video, to watch it again. */
    fun requeue(id: Int): DlnaQueue = items.firstOrNull { it.id == id }?.let(::append) ?: this

    /** Appends a removed video again. */
    fun restore(id: Int): DlnaQueue {
        val item = removed.firstOrNull { it.id == id } ?: return this
        return copy(removed = removed.filterNot { it.id == id }).append(item)
    }

    /** Puts a removed video right after the current one and makes it current. */
    fun playRemoved(id: Int): DlnaQueue {
        val item = removed.firstOrNull { it.id == id } ?: return this
        val position = currentIndex + 1
        val updated = items.toMutableList().apply { add(position, item) }
        return copy(items = updated, currentIndex = position, removed = removed.filterNot { it.id == id })
    }

    /** The queue split around the current video, as the shared queue sheet shows it. */
    fun snapshot(): CastQueueSnapshot =
        CastQueueSnapshot.split(items, currentIndex) { item, index -> item.toEntry(index) }
            .copy(removed = removed.map { it.toEntry(queueIndex = -1) })
            .withFailed(failedIds)

    private fun DlnaQueueItem.withId(newId: Int) = copy(id = newId)

    private fun DlnaQueueItem.toEntry(queueIndex: Int) = CastQueueEntry(
        id = id,
        queueIndex = queueIndex,
        episode = media.subtitle.ifEmpty { media.title },
        series = media.title.takeIf { media.subtitle.isNotEmpty() },
        imageUrl = media.imageUrl,
    )
}
