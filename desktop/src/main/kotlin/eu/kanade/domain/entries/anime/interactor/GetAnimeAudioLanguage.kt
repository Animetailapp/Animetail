package eu.kanade.domain.entries.anime.interactor

import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.repository.AnimeRepository

class GetAnimeAudioLanguage(
    private val animeRepository: AnimeRepository,
) {
    suspend fun await(animeId: Long): String = animeRepository.getAnimeById(animeId).audioLanguage

    fun resolve(anime: Anime, fallback: String): String =
        anime.audioLanguage.ifBlank { fallback }

    suspend fun set(animeId: Long, audioLanguage: String) {
        animeRepository.updateAnime(AnimeUpdate(id = animeId, audioLanguage = audioLanguage))
    }
}
