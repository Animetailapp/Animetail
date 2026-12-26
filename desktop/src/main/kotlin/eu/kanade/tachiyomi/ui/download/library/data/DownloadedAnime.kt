package eu.kanade.tachiyomi.ui.download.library.data

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.download.DownloadManager
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle

/**
 * Pure JVM loader mapping downloaded anime entries from [DownloadManager] into [DownloadedTitle] items.
 */
object DownloadedAnime {
    fun load(
        downloadManager: DownloadManager,
        sourceNameResolver: (Long) -> String = { it.toString() },
    ): List<DownloadedTitle> = downloadManager.getDownloadedTitles()
        .filter { it.entry.mediaType == MediaType.ANIME }
        .map { summary ->
            DownloadedTitle(
                id = summary.entry.id,
                title = summary.entry.title,
                sourceId = summary.entry.sourceId,
                sourceName = sourceNameResolver(summary.entry.sourceId),
                cover = summary.entry.customCoverPath ?: summary.entry.thumbnailUrl,
                count = summary.downloadedCount,
                bytes = summary.totalSizeBytes,
                inLibrary = summary.entry.favorite,
            )
        }
}
