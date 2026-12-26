package eu.kanade.domain.items.episode.interactor

import eu.kanade.tachiyomi.animesource.model.SEpisode
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.repository.EpisodeRepository

class SyncEpisodesWithSource(
    private val episodeRepository: EpisodeRepository,
) {
    suspend fun await(rawSourceEpisodes: List<SEpisode>, anime: Anime): List<Episode> {
        val existingByUrl = episodeRepository.getEpisodeByAnimeId(anime.id).associateBy { it.url }
        val now = System.currentTimeMillis()
        val toAdd = rawSourceEpisodes.mapIndexedNotNull { idx, remote ->
            if (remote.url in existingByUrl) return@mapIndexedNotNull null
            Episode(
                id = -1L,
                animeId = anime.id,
                seen = false,
                bookmark = false,
                fillermark = remote.fillermark,
                lastSecondSeen = 0L,
                totalSeconds = 0L,
                dateFetch = now,
                sourceOrder = idx.toLong(),
                url = remote.url,
                name = remote.name,
                dateUpload = remote.date_upload,
                episodeNumber = remote.episode_number.toDouble(),
                scanlator = remote.scanlator,
                summary = remote.summary,
                previewUrl = remote.preview_url,
                lastModifiedAt = now,
                version = 0L,
                dateUploadOverride = 0L,
                memo = JsonObject.EMPTY,
            )
        }
        return if (toAdd.isNotEmpty()) {
            episodeRepository.addAllEpisodes(toAdd)
        } else {
            emptyList()
        }
    }
}
