package mihon.domain.source.interactor

import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import kotlinx.serialization.json.JsonObject
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.repository.EpisodeRepository

class UpdateAnimeFromRemote(
    private val animeRepository: AnimeRepository,
    private val episodeRepository: EpisodeRepository,
) {
    suspend fun await(
        localAnime: Anime,
        remoteAnime: SAnime? = null,
        remoteEpisodes: List<SEpisode> = emptyList(),
    ): List<Episode> {
        if (remoteAnime != null) {
            animeRepository.updateAnime(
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
                    lastUpdate = System.currentTimeMillis(),
                ),
            )
        }
        if (remoteEpisodes.isEmpty()) return emptyList()
        val existingUrls = episodeRepository.getEpisodeByAnimeId(localAnime.id).map { it.url }.toSet()
        val now = System.currentTimeMillis()
        val added = remoteEpisodes.mapIndexedNotNull { idx, ep ->
            if (ep.url in existingUrls) return@mapIndexedNotNull null
            Episode(
                id = -1L,
                animeId = localAnime.id,
                seen = false,
                bookmark = false,
                fillermark = ep.fillermark,
                lastSecondSeen = 0L,
                totalSeconds = 0L,
                dateFetch = now,
                sourceOrder = idx.toLong(),
                url = ep.url,
                name = ep.name,
                dateUpload = ep.date_upload,
                episodeNumber = ep.episode_number.toDouble(),
                scanlator = ep.scanlator,
                summary = ep.summary,
                previewUrl = ep.preview_url,
                lastModifiedAt = now,
                version = 0L,
                dateUploadOverride = 0L,
                memo = JsonObject(emptyMap()),
            )
        }
        return if (added.isNotEmpty()) episodeRepository.addAllEpisodes(added) else emptyList()
    }
}
