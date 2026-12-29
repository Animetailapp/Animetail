package eu.kanade.domain.entries.anime.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import tachiyomi.domain.entries.anime.interactor.SetCustomAnimeInfo
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.entries.anime.model.CustomAnimeInfo

/** Sets the info shown instead of the source's one, keeping the downloads of the anime. */
@Inject
class SaveCustomAnimeInfo(
    private val setCustomAnimeInfo: SetCustomAnimeInfo,
    private val updateAnime: UpdateAnime,
    private val downloadManager: AnimeDownloadManager,
) {

    /** @param anime the anime as shown before the change, its title tells the current download folder. */
    suspend fun await(anime: Anime, info: CustomAnimeInfo) {
        // The download folder is named after the title shown, and only library entries show the custom one
        if (anime.favorite) downloadManager.renameAnime(anime, info.title ?: anime.ogTitle)
        setCustomAnimeInfo.set(info)
        // The custom info lives outside the database, so touch the row for the open screens to reload it
        updateAnime.await(AnimeUpdate(id = anime.id))
    }
}
