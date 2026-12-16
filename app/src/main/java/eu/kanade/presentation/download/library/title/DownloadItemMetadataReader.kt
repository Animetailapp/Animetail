package eu.kanade.presentation.download.library.title

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedVideoMetadata
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFile
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem

/** Reads what the disk knows about a downloaded file. The reads are slow and cached by whoever provides them. */
internal class DownloadItemMetadataReader(
    val readDuration: suspend (DownloadedFile) -> Long?,
    val readVideoMetadata: suspend (DownloadedFile) -> DownloadedVideoMetadata?,
    val readChapterPageCount: suspend (DownloadedFile) -> Int?,
    val readThumbnail: suspend (DownloadedFile) -> String?,
    val getCachedThumbnail: (DownloadedFile) -> String?,
)

@Composable
internal fun rememberDownloadDuration(
    item: DownloadedItem,
    anime: Boolean,
    reader: DownloadItemMetadataReader,
): State<Long?> = produceState(item.durationMs, item.durationMs, item.file) {
    value = item.durationMs ?: item.file?.takeIf { anime }?.let { reader.readDuration(it) }
}

@Composable
internal fun rememberDownloadedVideoMetadata(
    file: DownloadedFile?,
    anime: Boolean,
    reader: DownloadItemMetadataReader,
): State<DownloadedVideoMetadata?> = produceState(null, file, anime) {
    value = if (anime) file?.let { reader.readVideoMetadata(it) } else null
}

@Composable
internal fun rememberDownloadedChapterPageCount(
    file: DownloadedFile?,
    anime: Boolean,
    reader: DownloadItemMetadataReader,
): State<Int?> = produceState(file?.pageCount, file, anime) {
    value = file?.pageCount ?: if (!anime) file?.let { reader.readChapterPageCount(it) } else null
}

@Composable
internal fun rememberDownloadedThumbnail(
    file: DownloadedFile?,
    cachedThumbnail: String?,
    reader: DownloadItemMetadataReader,
): State<String?> = produceState(cachedThumbnail, file) {
    value = cachedThumbnail ?: file?.let { reader.readThumbnail(it) }
}
