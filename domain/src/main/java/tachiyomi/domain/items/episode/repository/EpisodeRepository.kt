package tachiyomi.domain.items.episode.repository

import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.model.EpisodeUpdate

interface EpisodeRepository {

    suspend fun addAllEpisodes(episodes: List<Episode>): List<Episode>

    suspend fun updateEpisode(episodeUpdate: EpisodeUpdate)

    suspend fun updateAllEpisodes(episodeUpdates: List<EpisodeUpdate>)

    suspend fun removeEpisodesWithIds(episodeIds: List<Long>)

    suspend fun getEpisodeByAnimeId(animeId: Long): List<Episode>

    suspend fun getEpisodesByAnimeIds(animeIds: List<Long>): Map<Long, List<Episode>>

    suspend fun getBookmarkedEpisodesByAnimeId(animeId: Long): List<Episode>

    suspend fun getEpisodeById(id: Long): Episode?

    suspend fun getEpisodeByAnimeIdAsFlow(animeId: Long): Flow<List<Episode>>

    /** The newest past upload date of each library anime, by anime id; anime without dated episodes are left out. */
    fun getLatestUploadsOfLibrary(): Flow<Map<Long, Long>>

    suspend fun getEpisodeByUrlAndAnimeId(url: String, animeId: Long): Episode?
}
