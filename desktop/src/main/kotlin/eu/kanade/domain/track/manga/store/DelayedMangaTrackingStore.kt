package eu.kanade.domain.track.manga.store

import java.util.concurrent.ConcurrentHashMap

data class DelayedMangaItem(
    val trackId: Long,
    val lastChapterRead: Double,
)

class DelayedMangaTrackingStore {
    private val items = ConcurrentHashMap<Long, Double>()

    fun add(trackId: Long, lastChapterRead: Double) {
        items.merge(trackId, lastChapterRead) { old, new -> maxOf(old, new) }
    }

    fun getItems(): List<DelayedMangaItem> =
        items.entries.map { (id, ch) -> DelayedMangaItem(trackId = id, lastChapterRead = ch) }

    fun remove(trackId: Long) {
        items.remove(trackId)
    }

    fun clear() {
        items.clear()
    }
}
