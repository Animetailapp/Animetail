package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video

/**
 * Pure JVM episode video loader matching Android's `EpisodeLoader`.
 */
object EpisodeLoader {
    suspend fun getLinks(
        source: AnimeSource,
        episode: SEpisode,
    ): List<Video> {
        val hosters = runCatching { source.getHosterList(episode) }.getOrDefault(emptyList())
        if (hosters.isNotEmpty()) {
            return hosters.flatMap { hoster ->
                runCatching { source.getVideoList(hoster) }.getOrDefault(hoster.videoList.orEmpty())
            }
        }
        return runCatching { source.getVideoList(episode) }.getOrDefault(emptyList())
    }
}
