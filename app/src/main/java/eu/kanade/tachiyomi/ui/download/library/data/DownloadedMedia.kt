package eu.kanade.tachiyomi.ui.download.library.data

import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFiles
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * What the downloads library needs from one kind of media. [DownloadedAnime] and [DownloadedManga] keep apart
 * everything that differs between episodes and chapters, so the callers never branch on the media.
 */
internal interface DownloadedMedia {
    /** True while the download cache is indexing the disk. */
    val indexing: StateFlow<Boolean>

    /** Every title with downloads that can be shown, with the folder holding them. */
    fun titles(): Flow<List<IndexedTitle>>

    /** One title with its downloaded items, or null when it doesn't exist or can't be shown. */
    fun details(id: Long): Flow<DownloadedTitleDetails?>

    suspend fun readFiles(folder: UniFile, includeDetails: Boolean): DownloadedFiles?

    /** Checks the disk itself, not the download cache. */
    suspend fun isOnDisk(titleId: Long, itemId: Long): Boolean

    /** The downloaded items of each title in playback order, checking the disk. */
    suspend fun downloadedSelection(titleIds: List<Long>): Map<Long, List<Long>>

    suspend fun setFinished(selection: Map<Long, List<Long>>, finished: Boolean): Boolean

    suspend fun setBookmarks(titleId: Long, ids: Set<Long>, bookmarked: Boolean)

    /** Flips the finished state of [item]. Returns false when it couldn't be updated. */
    suspend fun updateFinished(titleId: Long, item: DownloadedItem): Boolean

    /** Flips the bookmark of [item]. Returns false when it doesn't belong to the title. */
    suspend fun updateBookmark(titleId: Long, item: DownloadedItem): Boolean

    suspend fun deleteSelection(selection: Map<Long, Set<Long>>)

    fun refresh()

    suspend fun awaitIndex()
}

internal data class IndexedTitle(val title: DownloadedTitle, val folder: UniFile?)

internal data class TitleFiles<T>(val entry: T, val title: DownloadedTitle, val files: DownloadedFiles?)
