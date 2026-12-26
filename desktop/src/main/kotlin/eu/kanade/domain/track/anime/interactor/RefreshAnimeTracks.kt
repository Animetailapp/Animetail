package eu.kanade.domain.track.anime.interactor

import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository

class RefreshAnimeTracks(
    private val trackRepository: AnimeTrackRepository,
    private val trackerManager: TrackerManager,
) {
    suspend fun await(animeId: Long): List<Throwable> {
        val errors = mutableListOf<Throwable>()
        val tracks = trackRepository.getTracksByAnimeId(animeId)
        for (track in tracks) {
            val tracker = trackerManager.get(track.trackerId) ?: continue
            if (!tracker.isLoggedIn) continue
            runCatching {
                val refreshed = tracker.animeService.refresh(track)
                trackRepository.upsertAnime(refreshed)
            }.onFailure { errors.add(it) }
        }
        return errors
    }
}
