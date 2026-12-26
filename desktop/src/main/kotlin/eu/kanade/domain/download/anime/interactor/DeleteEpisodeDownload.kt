package eu.kanade.domain.download.anime.interactor

import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

class DeleteEpisodeDownload(
    private val downloadManager: AnimeDownloadManager,
) {
    fun awaitAll(anime: Anime, sourceName: String = anime.source.toString(), vararg episodes: Episode) {
        episodes.forEach { ep ->
            val dir = downloadManager.provider.findEpisodeDir(sourceName, anime.title, ep.name)
            if (dir != null && dir.deleteRecursively()) {
                downloadManager.cache.removeEpisode(sourceName, anime.title, ep.name)
            }
        }
    }
}
