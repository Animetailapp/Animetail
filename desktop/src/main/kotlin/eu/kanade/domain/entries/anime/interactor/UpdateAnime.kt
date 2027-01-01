package eu.kanade.domain.entries.anime.interactor

import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.repository.AnimeRepository

class UpdateAnime(
    private val animeRepository: AnimeRepository,
) {
    suspend fun await(animeUpdate: AnimeUpdate): Boolean =
        animeRepository.updateAnime(animeUpdate)

    suspend fun awaitAll(animeUpdates: List<AnimeUpdate>): Boolean =
        animeRepository.updateAllAnime(animeUpdates)

    suspend fun awaitUpdateFromSource(
        localAnime: Anime,
        remoteAnime: SAnime,
        manualFetch: Boolean,
        coverCache: AnimeCoverCache? = null,
    ): Boolean {
        val thumbnailChanged = remoteAnime.thumbnail_url != null && remoteAnime.thumbnail_url != localAnime.thumbnailUrl
        val now = System.currentTimeMillis()
        val updated = animeRepository.updateAnime(
            AnimeUpdate(
                id = localAnime.id,
                title = remoteAnime.title,
                artist = remoteAnime.artist,
                author = remoteAnime.author,
                description = remoteAnime.description,
                genre = remoteAnime.getGenres(),
                status = remoteAnime.status.toLong(),
                thumbnailUrl = remoteAnime.thumbnail_url ?: localAnime.thumbnailUrl,
                initialized = true,
                lastUpdate = now,
            ),
        )
        if (updated && (manualFetch || thumbnailChanged)) {
            localAnime.thumbnailUrl?.let {
                coverCache?.deleteFromCache(it, deleteCustom = false, animeId = localAnime.id)
            }
        }
        return updated
    }
}
