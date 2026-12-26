package eu.kanade.domain.track.anime.interactor

import tachiyomi.domain.track.anime.model.AnimeTrack
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository

class AddAnimeTracks(
    private val trackRepository: AnimeTrackRepository,
) {
    suspend fun bind(track: AnimeTrack) {
        trackRepository.upsertAnime(track)
    }

    suspend fun bindAll(tracks: List<AnimeTrack>) {
        trackRepository.upsertAllAnime(tracks)
    }
}
