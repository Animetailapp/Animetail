package eu.kanade.domain.track.anime.interactor

import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.track.anime.model.AnimeTrack

class SyncEpisodeProgressWithTrack(
    private val episodeRepository: EpisodeRepository,
) {
    suspend fun await(animeId: Long, remoteTrack: AnimeTrack) {
        val episodes = episodeRepository.getEpisodeByAnimeId(animeId)
        val updates = episodes
            .filter { !it.seen && it.episodeNumber >= 0.0 && it.episodeNumber <= remoteTrack.lastEpisodeSeen }
            .map { EpisodeUpdate(id = it.id, seen = true) }
        if (updates.isNotEmpty()) {
            episodeRepository.updateAllEpisodes(updates)
        }
    }
}
