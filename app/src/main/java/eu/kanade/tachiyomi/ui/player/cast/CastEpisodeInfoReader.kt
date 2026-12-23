package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.net.Uri
import eu.kanade.tachiyomi.animesource.AnimeSource
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

/**
 * Reads what a cast device shows for an episode as the library has it when the episode is sent.
 * A screen keeps the anime it loaded, and editing its title or cover doesn't change that copy:
 * the custom title lives outside the database and the custom cover in a file.
 */
class CastEpisodeInfoReader(context: Context) {

    private val graph = context.applicationContext.appGraph

    suspend fun read(anime: Anime, episode: Episode): CastEpisodeInfo = read(anime, episode.id, episode.name)

    /** @param episodeName shown when the episode can't be read, as for one not in the library. */
    suspend fun read(
        anime: Anime?,
        episodeId: Long?,
        episodeName: String,
        source: AnimeSource? = null,
    ): CastEpisodeInfo {
        val currentAnime = anime?.let { current(it) }
        val currentEpisode = episodeId?.let { withIOContext { graph.getEpisode.await(it) } }
        return CastEpisodeInfo(
            episodeId = episodeId,
            source = source ?: currentAnime?.let { graph.animeSourceManager.get(it.source) },
            animeTitle = currentAnime?.title.orEmpty(),
            episodeName = currentEpisode?.name ?: episodeName,
            artwork = currentAnime?.let(::artworkOf),
        )
    }

    /** [anime] as stored now, or as given when it can't be read. */
    suspend fun current(anime: Anime): Anime = withIOContext { graph.getAnime.await(anime.id) } ?: anime

    /** The cover of [anime], the custom one first, the way the library shows it. */
    fun artworkOf(anime: Anime): CastArtwork? {
        val customCover = graph.animeCoverCache.getCustomCoverFile(anime.id)
            .takeIf { anime.favorite && it.exists() }
            ?.let { CastArtwork.OnDevice(Uri.fromFile(it).toString(), it.lastModified()) }
        return CastArtwork.of(anime.thumbnailUrl, anime.coverLastModified, customCover)
    }
}
