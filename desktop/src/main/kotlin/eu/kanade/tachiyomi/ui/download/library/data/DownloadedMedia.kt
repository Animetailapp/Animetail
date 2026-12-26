package eu.kanade.tachiyomi.ui.download.library.data

import com.animetail.desktop.download.DownloadManager
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume
import java.io.File

/**
 * Pure JVM catalog loader aggregating downloaded anime/manga titles and volume capacity.
 */
object DownloadedMedia {
    fun loadCatalog(
        downloadManager: DownloadManager,
        anime: Boolean,
        storageDir: File? = null,
        sourceNameResolver: (Long) -> String = { it.toString() },
    ): DownloadCatalog {
        val titles = if (anime) {
            DownloadedAnime.load(downloadManager, sourceNameResolver)
        } else {
            DownloadedManga.load(downloadManager, sourceNameResolver)
        }
        val volume = storageDir?.takeIf { it.exists() }?.let { dir ->
            DownloadVolume(
                path = dir.absolutePath,
                totalBytes = dir.totalSpace.takeIf { it > 0L },
                availableBytes = dir.usableSpace.takeIf { it >= 0L },
            )
        }
        return DownloadCatalog(titles = titles, volume = volume, measuring = false)
    }
}
