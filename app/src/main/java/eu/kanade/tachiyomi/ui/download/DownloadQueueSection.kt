package eu.kanade.tachiyomi.ui.download

import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload

sealed interface DownloadQueueEntry {
    data class Manga(val download: MangaDownload) : DownloadQueueEntry
    data class Anime(val download: AnimeDownload) : DownloadQueueEntry
}

data class DownloadQueueSection(
    val id: Long,
    val name: String,
    val downloads: List<DownloadQueueEntry>,
)

/**
 * The queue with [moved] at its very top or bottom. The queue is shown grouped by source, so [moved]
 * goes to the edge of its group and its group to the edge of the queue: moving it within its group
 * alone leaves it behind the downloads of the other sources.
 *
 * @param groups the queue's downloads grouped as shown, in order.
 */
internal fun <Item> moveToEdge(groups: List<List<Item>>, moved: Item, toTop: Boolean): List<Item> {
    val groupIndex = groups.indexOfFirst { moved in it }
    if (groupIndex == -1) return groups.flatten()
    val rest = groups[groupIndex] - moved
    val movedGroup = if (toTop) listOf(moved) + rest else rest + moved
    val others = groups.filterIndexed { index, _ -> index != groupIndex }
    return (if (toTop) listOf(movedGroup) + others else others + listOf(movedGroup)).flatten()
}

internal fun <Item, Key> reconcileQueueOrder(
    requested: List<Item>,
    current: List<Item>,
    key: (Item) -> Key,
): List<Item> {
    val currentByKey = current.associateBy(key)
    val requestedKeys = requested.map(key).distinct()
    val ordered = requestedKeys.mapNotNull(currentByKey::get)
    val orderedKeys = requestedKeys.toSet()
    return ordered + current.filter { key(it) !in orderedKeys }
}
