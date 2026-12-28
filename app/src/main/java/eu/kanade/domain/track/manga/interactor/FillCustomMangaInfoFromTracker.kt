package eu.kanade.domain.track.manga.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.manga.interactor.GetCustomMangaInfo
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.interactor.SetCustomMangaInfo
import tachiyomi.domain.entries.manga.model.CustomMangaInfo
import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.track.manga.model.MangaTrack
import tachiyomi.source.local.entries.manga.isLocal

/**
 * Shows the tracker's title, author, artist and description on a newly tracked manga. What the tracker doesn't have
 * keeps coming from the extension, and so do the genres, which some extensions use to tell the kind of entry apart.
 */
@Inject
class FillCustomMangaInfoFromTracker(
    private val trackPreferences: TrackPreferences,
    private val getManga: GetManga,
    private val getCustomMangaInfo: GetCustomMangaInfo,
    private val setCustomMangaInfo: SetCustomMangaInfo,
    private val updateManga: UpdateManga,
    private val downloadManager: MangaDownloadManager,
) {

    @Suppress("TooGenericExceptionCaught")
    suspend fun await(tracker: MangaTracker, track: MangaTrack) {
        if (!trackPreferences.useTrackerInfo.get()) return
        val manga = getManga.await(track.mangaId) ?: return
        // Only library entries show custom info
        if (!manga.favorite || manga.isLocal()) return

        try {
            val metadata = tracker.getMangaMetadata(track) ?: return
            val info = metadata.fillMissing(manga.id, getCustomMangaInfo.get(manga.id))
            // The download folder is named after the title shown
            info.title?.let { downloadManager.renameManga(manga, it) }
            setCustomMangaInfo.set(info)
            // The custom info lives outside the database and isn't part of Manga's equality, so the open screens and
            // the library only reload it when a column changes.
            updateManga.await(MangaUpdate(manga.id) { coverLastModified = manga.coverLastModified + 1 })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Trackers without metadata throw NotImplementedError
            logcat(LogPriority.WARN, e) { "Could not get the tracker info for manga ${manga.id}" }
        }
    }
}

/** Keeps every field the user already edited. */
internal fun TrackMangaMetadata.fillMissing(mangaId: Long, current: CustomMangaInfo?): CustomMangaInfo {
    return CustomMangaInfo(
        id = mangaId,
        title = current?.title ?: title?.takeIf { it.isNotBlank() },
        author = current?.author ?: authors?.takeIf { it.isNotBlank() },
        artist = current?.artist ?: artists?.takeIf { it.isNotBlank() },
        description = current?.description ?: description?.takeIf { it.isNotBlank() },
        genre = current?.genre,
        status = current?.status,
    )
}
