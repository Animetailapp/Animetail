package eu.kanade.domain.track.anime.service

import eu.kanade.domain.track.anime.store.DelayedAnimeTrackingStore
import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository

class DelayedAnimeTrackingUpdateJob(
    private val store: DelayedAnimeTrackingStore,
    private val trackRepository: AnimeTrackRepository,
    private val trackerManager: TrackerManager,
) {
    suspend fun flush(): Int {
        var updated = 0
        val allTracks = trackRepository.getAnimeTracks()
        for (item in store.getItems()) {
            val track = allTracks.firstOrNull { it.id == item.trackId }
                ?: trackRepository.getTrackByAnimeId(item.trackId)
                ?: continue
            val tracker = trackerManager.get(track.trackerId) ?: continue
            if (!tracker.isLoggedIn) continue
            runCatching {
                tracker.animeService.update(track.copy(lastEpisodeSeen = item.lastEpisodeSeen))
                trackRepository.upsertAnime(track.copy(lastEpisodeSeen = item.lastEpisodeSeen))
                store.remove(item.trackId)
                updated++
            }
        }
        return updated
    }
}
