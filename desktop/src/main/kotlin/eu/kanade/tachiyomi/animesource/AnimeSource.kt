package eu.kanade.tachiyomi.animesource

import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.HttpServer
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SAnimeEpisodeUpdate
import eu.kanade.tachiyomi.animesource.model.SAnimeSeasonUpdate
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle

interface AnimeSource {
    val id: Long
    val name: String
    val lang: String get() = ""

    suspend fun getAnimeEpisodeUpdate(
        anime: SAnime,
        episodes: List<SEpisode>,
        fetchDetails: Boolean,
        fetchEpisodes: Boolean,
    ): SAnimeEpisodeUpdate {
        val updatedAnime = if (fetchDetails) {
            try {
                getAnimeDetails(anime)
            } catch (_: LinkageError) {
                anime
            } catch (_: AbstractMethodError) {
                anime
            }
        } else {
            anime
        }
        val updatedEpisodes = if (fetchEpisodes) {
            try {
                getEpisodeList(anime)
            } catch (_: LinkageError) {
                episodes
            } catch (_: AbstractMethodError) {
                episodes
            }
        } else {
            episodes
        }
        return SAnimeEpisodeUpdate(updatedAnime, updatedEpisodes)
    }

    suspend fun getAnimeSeasonUpdate(
        anime: SAnime,
        seasons: List<SAnime>,
        fetchDetails: Boolean,
        fetchSeasons: Boolean,
    ): SAnimeSeasonUpdate {
        val updatedAnime = if (fetchDetails) {
            try {
                getAnimeDetails(anime)
            } catch (_: LinkageError) {
                anime
            } catch (_: AbstractMethodError) {
                anime
            }
        } else {
            anime
        }
        val updatedSeasons = if (fetchSeasons) {
            try {
                getSeasonList(anime)
            } catch (_: LinkageError) {
                seasons
            } catch (_: AbstractMethodError) {
                seasons
            }
        } else {
            seasons
        }
        return SAnimeSeasonUpdate(updatedAnime, updatedSeasons)
    }

    @Deprecated("Use suspend getAnimeUpdate", ReplaceWith("getAnimeUpdate(anime)"))
    fun fetchAnimeDetails(anime: SAnime): Observable<SAnime> = throw IllegalStateException("Not used")

    suspend fun getAnimeDetails(anime: SAnime): SAnime = fetchAnimeDetails(anime).awaitSingle()

    @Deprecated("Use suspend getEpisodeList", ReplaceWith("getEpisodeList(anime)"))
    fun fetchEpisodeList(anime: SAnime): Observable<List<SEpisode>> = throw IllegalStateException("Not used")

    suspend fun getEpisodeList(anime: SAnime): List<SEpisode> = fetchEpisodeList(anime).awaitSingle()

    suspend fun getSeasonList(anime: SAnime): List<SAnime> = emptyList()

    suspend fun getHosterList(episode: SEpisode): List<Hoster> = emptyList()

    suspend fun getVideoList(hoster: Hoster): List<Video> = hoster.videoList.orEmpty()

    @Deprecated("Use suspend getVideoList", ReplaceWith("getVideoList(episode)"))
    fun fetchVideoList(episode: SEpisode): Observable<List<Video>> = throw IllegalStateException("Not used")

    suspend fun getVideoList(episode: SEpisode): List<Video> = fetchVideoList(episode).awaitSingle()

    suspend fun resolveVideo(video: Video): Video? = video

    fun createHttpServer(): HttpServer? = null
}
