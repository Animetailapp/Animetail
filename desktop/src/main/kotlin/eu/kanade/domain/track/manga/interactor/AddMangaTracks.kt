package eu.kanade.domain.track.manga.interactor

import tachiyomi.domain.track.manga.model.MangaTrack
import tachiyomi.domain.track.manga.repository.MangaTrackRepository

class AddMangaTracks(
    private val trackRepository: MangaTrackRepository,
) {
    suspend fun bind(track: MangaTrack) {
        trackRepository.upsertManga(track)
    }

    suspend fun bindAll(tracks: List<MangaTrack>) {
        trackRepository.upsertAllManga(tracks)
    }
}
