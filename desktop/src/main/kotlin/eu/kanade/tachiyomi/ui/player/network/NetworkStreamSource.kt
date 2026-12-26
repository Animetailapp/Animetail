package eu.kanade.tachiyomi.ui.player.network

import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SAnimeEpisodeUpdate
import eu.kanade.tachiyomi.animesource.model.SAnimeSeasonUpdate
import eu.kanade.tachiyomi.animesource.model.SEpisode

/**
 * Minimal source used when playing manual network streams so player components can rely on a
 * non-null [AnimeSource] instance.
 */
object NetworkStreamSource : AnimeSource {
    override val id: Long = Long.MIN_VALUE + 42L
    override val name: String = "Network Stream"

    override suspend fun getSeasonList(anime: SAnime): List<SAnime> = emptyList()

    override suspend fun getAnimeEpisodeUpdate(
        anime: SAnime,
        episodes: List<SEpisode>,
        fetchDetails: Boolean,
        fetchEpisodes: Boolean,
    ): SAnimeEpisodeUpdate {
        throw UnsupportedOperationException("Manual network stream does not support episode updates")
    }

    override suspend fun getAnimeSeasonUpdate(
        anime: SAnime,
        seasons: List<SAnime>,
        fetchDetails: Boolean,
        fetchSeasons: Boolean,
    ): SAnimeSeasonUpdate {
        throw UnsupportedOperationException("Manual network stream does not support season updates")
    }
}
