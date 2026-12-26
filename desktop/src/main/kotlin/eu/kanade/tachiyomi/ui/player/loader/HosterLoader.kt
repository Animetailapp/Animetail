package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video

/**
 * Pure JVM hoster list loader matching Android's `HosterLoader`.
 */
object HosterLoader {
    suspend fun loadHosters(
        source: AnimeSource,
        episode: SEpisode,
        stateWriter: HosterStateWriter? = null,
    ): List<Hoster> {
        val hosters = source.getHosterList(episode)
        hosters.forEach { stateWriter?.setReady(it.hosterName) }
        return hosters
    }

    suspend fun loadVideosForHoster(
        source: AnimeSource,
        hoster: Hoster,
        stateWriter: HosterStateWriter? = null,
    ): List<Video> {
        stateWriter?.setLoading(hoster.hosterName)
        return runCatching {
            source.getVideoList(hoster).also {
                stateWriter?.setReady(hoster.hosterName)
            }
        }.getOrElse {
            stateWriter?.setError(hoster.hosterName)
            emptyList()
        }
    }
}
