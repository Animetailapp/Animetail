package eu.kanade.domain.entries.anime.interactor

import eu.kanade.tachiyomi.animesource.model.SAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.repository.AnimeRelationRepository
import tachiyomi.domain.entries.anime.repository.AnimeRepository

class SyncRelatedAnimeWithSource(
    private val animeRepository: AnimeRepository,
    private val relationRepository: AnimeRelationRepository,
) {
    suspend fun await(
        parentAnime: Anime,
        groups: List<Pair<String, List<SAnime>>>,
        fetchedAt: Long = System.currentTimeMillis(),
    ) {
        val mapped = groups.map { (name, items) ->
            val ids = items.mapNotNull { remote ->
                val existing = animeRepository.getAnimeByUrlAndSourceId(remote.url, parentAnime.source)
                existing?.id ?: animeRepository.insertAnime(
                    parentAnime.copy(
                        id = -1L,
                        url = remote.url,
                        ogTitle = remote.title,
                        thumbnailUrl = remote.thumbnail_url,
                        favorite = false,
                        initialized = false,
                    ),
                )
            }
            name to ids
        }
        relationRepository.replaceRelations(parentAnime.id, mapped, fetchedAt)
    }
}
