package eu.kanade.domain.track.manga.service

import eu.kanade.domain.track.manga.store.DelayedMangaTrackingStore
import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.track.manga.repository.MangaTrackRepository

class DelayedMangaTrackingUpdateJob(
    private val store: DelayedMangaTrackingStore,
    private val trackRepository: MangaTrackRepository,
    private val trackerManager: TrackerManager,
) {
    suspend fun flush(): Int {
        var updated = 0
        val allTracks = trackRepository.getMangaTracks()
        for (item in store.getItems()) {
            val track = allTracks.firstOrNull { it.id == item.trackId }
                ?: trackRepository.getTrackByMangaId(item.trackId)
                ?: continue
            val tracker = trackerManager.get(track.trackerId) ?: continue
            if (!tracker.isLoggedIn) continue
            runCatching {
                tracker.mangaService.update(track.copy(lastChapterRead = item.lastChapterRead))
                trackRepository.upsertManga(track.copy(lastChapterRead = item.lastChapterRead))
                store.remove(item.trackId)
                updated++
            }
        }
        return updated
    }
}
