package eu.kanade.domain.items.episode.interactor

import eu.kanade.domain.download.anime.interactor.DeleteEpisodeDownload
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.model.EpisodeUpdate
import tachiyomi.domain.items.episode.repository.EpisodeRepository

class SetSeenStatus(
    private val episodeRepository: EpisodeRepository,
    private val deleteEpisodeDownload: DeleteEpisodeDownload? = null,
) {
    suspend fun await(seen: Boolean, vararg episodes: Episode): Result {
        val updates = episodes.map { EpisodeUpdate(id = it.id, seen = seen, lastSecondSeen = if (seen) null else 0L) }
        episodeRepository.updateAllEpisodes(updates)
        return Result.Success
    }

    suspend fun await(anime: Anime, seen: Boolean): Result {
        val episodes = episodeRepository.getEpisodeByAnimeId(anime.id)
        if (seen && deleteEpisodeDownload != null) {
            deleteEpisodeDownload.awaitAll(anime, anime.source.toString(), *episodes.toTypedArray())
        }
        return await(seen, *episodes.toTypedArray())
    }

    sealed interface Result {
        data object Success : Result
        data object NoEpisodes : Result
    }
}
