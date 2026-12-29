package eu.kanade.tachiyomi.data.subtitle

import android.content.Context
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadProvider
import eu.kanade.tachiyomi.data.subtitle.SubtitleException.Reason
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.source.local.entries.anime.isLocal
import java.io.File

/**
 * The online subtitles kept for episodes, wherever they are stored (see [EpisodeSubtitleStore]).
 * Episodes are told apart by their source and URL, since the ids of deleted ones are used again.
 */
@Inject
@SingleIn(AppScope::class)
class EpisodeSubtitles(
    context: Context,
    private val downloadProvider: AnimeDownloadProvider,
) {
    private val store = EpisodeSubtitleStore(File(context.filesDir, "online_subtitles"))

    /** The subtitle kept for [episode], or null. */
    suspend fun find(anime: Anime, episode: Episode, source: AnimeSource?): StoredSubtitle? = withIOContext {
        // Network streams all share one negative id
        if (episode.id < 0) return@withIOContext null
        try {
            store.find(key(anime, episode), episodeDir(anime, episode, source))
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Couldn't look up the online subtitle of ${episode.name}" }
            null
        }
    }

    internal suspend fun savePicked(
        anime: Anime,
        episode: Episode,
        source: AnimeSource?,
        subtitle: DownloadedSubtitle,
        language: String,
    ): StoredSubtitle = withIOContext {
        try {
            store.save(key(anime, episode), episodeDir(anime, episode, source), subtitle, language, picked = true)
                // Saved, but not with the download
                ?: store.find(key(anime, episode), episodeDir = null)!!
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Couldn't save the online subtitle of ${episode.name}" }
            store.find(key(anime, episode), episodeDir = null) ?: throw SubtitleException(Reason.STORAGE, e)
        }
    }

    internal fun saveAutomatic(
        anime: Anime,
        episode: Episode,
        directory: UniFile,
        subtitle: DownloadedSubtitle,
        language: String,
    ) {
        store.save(key(anime, episode), directory, subtitle, language, picked = false)
    }

    internal fun addToDownload(anime: Anime, episode: Episode, directory: UniFile): Boolean =
        store.addToDownload(key(anime, episode), directory)

    /** Remembers whether [episode] plays with its online subtitle, or the user went back to another. */
    fun setSelected(anime: Anime, episode: Episode, isSelected: Boolean) {
        store.setSelected(key(anime, episode), isSelected)
    }

    private fun key(anime: Anime, episode: Episode) = "${anime.source}/${anime.url}/${episode.url}"

    private fun episodeDir(anime: Anime, episode: Episode, source: AnimeSource?): UniFile? {
        if (source == null || source.isLocal() || episode.id < 0) return null
        return downloadProvider.findEpisodeDir(episode.name, episode.scanlator, episode.url, anime.title, source)
            ?.takeIf { it.isDirectory }
    }
}
