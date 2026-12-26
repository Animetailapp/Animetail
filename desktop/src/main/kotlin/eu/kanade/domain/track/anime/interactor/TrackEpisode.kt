package eu.kanade.domain.track.anime.interactor

import eu.kanade.domain.track.anime.store.DelayedAnimeTrackingStore
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository

class TrackEpisode(
    private val trackPreferences: TrackPreferences,
    private val trackerManager: TrackerManager,
    private val trackRepository: AnimeTrackRepository,
    private val delayedStore: DelayedAnimeTrackingStore,
) {
    suspend fun await(animeId: Long, episodeNumber: Double) {
        if (!trackPreferences.autoUpdateTrack.get()) return
        val tracks = trackRepository.getTracksByAnimeId(animeId)
        for (track in tracks) {
            if (episodeNumber <= track.lastEpisodeSeen) continue
            val tracker = trackerManager.get(track.trackerId) ?: continue
            if (!tracker.isLoggedIn) continue
            val updated = track.copy(lastEpisodeSeen = episodeNumber)
            val result = runCatching { tracker.animeService.update(updated) }
            if (result.isSuccess) {
                trackRepository.upsertAnime(updated)
            } else {
                delayedStore.add(track.id, episodeNumber)
            }
        }
    }
}
