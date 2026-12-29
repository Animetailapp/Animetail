package eu.kanade.domain.entries.anime.interactor

import eu.kanade.tachiyomi.animesource.model.SAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.items.season.service.SeasonRecognition

class SyncSeasonsWithSource(
    private val animeRepository: AnimeRepository,
) {
    suspend fun await(parentAnime: Anime, remoteSeasons: List<SAnime>): List<Anime> {
        val existing = animeRepository.getChildrenByParentId(parentAnime.id).associateBy { it.url }
        val result = mutableListOf<Anime>()
        remoteSeasons.forEachIndexed { index, remote ->
            val recognized = SeasonRecognition.parseSeasonNumber(
                animeTitle = parentAnime.title,
                seasonName = remote.title,
                seasonNumber = remote.season_number,
            )
            val seasonNumber = if (recognized > -1.0 || recognized == -2.0) recognized else index + 1.0
            val match = existing[remote.url] ?: animeRepository.getAnimeByUrlAndSourceId(remote.url, parentAnime.source)
            if (match != null) {
                animeRepository.updateAnime(
                    AnimeUpdate(
                        id = match.id,
                        parentId = parentAnime.id,
                        seasonNumber = seasonNumber,
                        title = remote.title,
                        thumbnailUrl = remote.thumbnail_url,
                    ),
                )
                result.add(animeRepository.getAnimeById(match.id))
            } else {
                val id = animeRepository.insertAnime(
                    parentAnime.copy(
                        id = -1L,
                        url = remote.url,
                        ogTitle = remote.title,
                        thumbnailUrl = remote.thumbnail_url,
                        parentId = parentAnime.id,
                        seasonNumber = seasonNumber,
                        favorite = false,
                        initialized = false,
                    ),
                ) ?: return@forEachIndexed
                result.add(animeRepository.getAnimeById(id))
            }
        }
        return result
    }
}
