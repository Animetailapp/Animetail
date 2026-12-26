package eu.kanade.domain.track.manga.interactor

import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.track.manga.repository.MangaTrackRepository

class RefreshMangaTracks(
    private val trackRepository: MangaTrackRepository,
    private val trackerManager: TrackerManager,
) {
    suspend fun await(mangaId: Long): List<Throwable> {
        val errors = mutableListOf<Throwable>()
        val tracks = trackRepository.getTracksByMangaId(mangaId)
        for (track in tracks) {
            val tracker = trackerManager.get(track.trackerId) ?: continue
            if (!tracker.isLoggedIn) continue
            runCatching {
                val refreshed = tracker.mangaService.refresh(track)
                trackRepository.upsertManga(refreshed)
            }.onFailure { errors.add(it) }
        }
        return errors
    }
}
