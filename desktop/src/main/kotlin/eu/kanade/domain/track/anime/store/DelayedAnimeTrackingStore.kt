package eu.kanade.domain.track.anime.store

import java.util.concurrent.ConcurrentHashMap

data class DelayedAnimeItem(
    val trackId: Long,
    val lastEpisodeSeen: Double,
)

class DelayedAnimeTrackingStore {
    private val items = ConcurrentHashMap<Long, Double>()

    fun add(trackId: Long, lastEpisodeSeen: Double) {
        items.merge(trackId, lastEpisodeSeen) { old, new -> maxOf(old, new) }
    }

    fun getItems(): List<DelayedAnimeItem> =
        items.entries.map { (id, ep) -> DelayedAnimeItem(trackId = id, lastEpisodeSeen = ep) }

    fun remove(trackId: Long) {
        items.remove(trackId)
    }

    fun clear() {
        items.clear()
    }
}
