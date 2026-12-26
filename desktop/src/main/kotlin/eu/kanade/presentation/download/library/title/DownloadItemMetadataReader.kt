package eu.kanade.presentation.download.library.title

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import java.io.File

/**
 * Pure JVM file metadata for a downloaded episode or chapter.
 */
data class DownloadedFile(
    val filePath: String,
    val fileName: String,
    val bytes: Long,
    val modifiedAt: Long = 0L,
    val pageCount: Int? = null,
)

/**
 * Pure JVM video metadata read from a downloaded episode file.
 */
data class DownloadedVideoMetadata(
    val width: Int? = null,
    val height: Int? = null,
    val videoMime: String? = null,
    val videoBitrate: Long? = null,
    val frameRate: Float? = null,
    val audioMime: String? = null,
    val audioBitrate: Long? = null,
    val audioSampleRate: Int? = null,
    val audioChannels: Int? = null,
    val videoTrackCount: Int = 0,
    val audioTrackCount: Int = 0,
    val subtitleTrackCount: Int = 0,
)

/**
 * Pure JVM downloaded item (episode or chapter) model for `presentation/download/library/title/`.
 */
data class DownloadedItem(
    val id: Long,
    val name: String,
    val number: Double = 0.0,
    val scanlator: String? = null,
    val file: DownloadedFile? = null,
    val durationMs: Long? = null,
    val positionMs: Long = 0L,
    val started: Boolean = false,
    val finished: Boolean = false,
    val bookmarked: Boolean = false,
    val previewUrl: String? = null,
) {
    fun progressFraction(resolvedDurationMs: Long? = durationMs): Float? {
        val total = resolvedDurationMs ?: return null
        if (total <= 0L || positionMs <= 0L) return null
        return (positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

/**
 * Pure JVM title details model for [DownloadedItems] and [DownloadedTitleHero].
 */
data class DownloadedTitleDetails(
    val id: Long,
    val title: String,
    val sourceName: String,
    val cover: Any?,
    val backdrop: Any? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val totalBytes: Long = 0L,
    val items: List<DownloadedItem> = emptyList(),
)

/** Reads metadata from disk for a downloaded file. */
class DownloadItemMetadataReader(
    val readDuration: suspend (DownloadedFile) -> Long? = { null },
    val readVideoMetadata: suspend (DownloadedFile) -> DownloadedVideoMetadata? = { null },
    val readChapterPageCount: suspend (DownloadedFile) -> Int? = { file ->
        val dir = File(file.filePath)
        if (dir.isDirectory) {
            dir.listFiles()?.count { f ->
                f.isFile && f.extension.lowercase() in IMAGE_EXTENSIONS
            }
        } else {
            file.pageCount
        }
    },
    val readThumbnail: suspend (DownloadedFile) -> String? = { null },
    val getCachedThumbnail: (DownloadedFile) -> String? = { null },
) {
    companion object {
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "avif", "bmp")

        fun defaultLocal(): DownloadItemMetadataReader = DownloadItemMetadataReader()
    }
}

@Composable
fun rememberDownloadDuration(
    item: DownloadedItem,
    anime: Boolean,
    reader: DownloadItemMetadataReader,
): State<Long?> = produceState(item.durationMs, item.durationMs, item.file, anime) {
    value = item.durationMs ?: item.file?.takeIf { anime }?.let { reader.readDuration(it) }
}

@Composable
fun rememberDownloadedVideoMetadata(
    file: DownloadedFile?,
    anime: Boolean,
    reader: DownloadItemMetadataReader,
): State<DownloadedVideoMetadata?> = produceState(null, file, anime) {
    value = if (anime) file?.let { reader.readVideoMetadata(it) } else null
}

@Composable
fun rememberDownloadedChapterPageCount(
    file: DownloadedFile?,
    anime: Boolean,
    reader: DownloadItemMetadataReader,
): State<Int?> = produceState(file?.pageCount, file, anime) {
    value = file?.pageCount ?: if (!anime) file?.let { reader.readChapterPageCount(it) } else null
}

@Composable
fun rememberDownloadedThumbnail(
    file: DownloadedFile?,
    cachedThumbnail: String?,
    reader: DownloadItemMetadataReader,
): State<String?> = produceState(cachedThumbnail, file) {
    value = cachedThumbnail ?: file?.let { reader.readThumbnail(it) }
}
