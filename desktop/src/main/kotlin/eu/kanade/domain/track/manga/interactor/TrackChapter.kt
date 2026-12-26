package eu.kanade.domain.track.manga.interactor

import eu.kanade.domain.track.manga.store.DelayedMangaTrackingStore
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.track.manga.repository.MangaTrackRepository

class TrackChapter(
    private val trackPreferences: TrackPreferences,
    private val trackerManager: TrackerManager,
    private val trackRepository: MangaTrackRepository,
    private val delayedStore: DelayedMangaTrackingStore,
) {
    suspend fun await(mangaId: Long, chapterNumber: Double) {
        if (!trackPreferences.autoUpdateTrack.get()) return
        val tracks = trackRepository.getTracksByMangaId(mangaId)
        for (track in tracks) {
            if (chapterNumber <= track.lastChapterRead) continue
            val tracker = trackerManager.get(track.trackerId) ?: continue
            if (!tracker.isLoggedIn) continue
            val updated = track.copy(lastChapterRead = chapterNumber)
            val result = runCatching { tracker.mangaService.update(updated) }
            if (result.isSuccess) {
                trackRepository.upsertManga(updated)
            } else {
                delayedStore.add(track.id, chapterNumber)
            }
        }
    }
}
