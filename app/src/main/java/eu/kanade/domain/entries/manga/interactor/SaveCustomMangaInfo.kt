package eu.kanade.domain.entries.manga.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import tachiyomi.domain.entries.manga.interactor.SetCustomMangaInfo
import tachiyomi.domain.entries.manga.model.CustomMangaInfo
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaUpdate

/** Sets the info shown instead of the source's one, keeping the downloads of the manga. */
@Inject
class SaveCustomMangaInfo(
    private val setCustomMangaInfo: SetCustomMangaInfo,
    private val updateManga: UpdateManga,
    private val downloadManager: MangaDownloadManager,
) {

    /** @param manga the manga as shown before the change, its title tells the current download folder. */
    suspend fun await(manga: Manga, info: CustomMangaInfo) {
        // The download folder is named after the title shown, and only library entries show the custom one
        if (manga.favorite) downloadManager.renameManga(manga, info.title ?: manga.ogTitle)
        setCustomMangaInfo.set(info)
        // The custom info lives outside the database and isn't part of Manga's equality, so the open screens and
        // the library only reload it when a column changes.
        updateManga.await(MangaUpdate(manga.id) { coverLastModified = manga.coverLastModified + 1 })
    }
}
