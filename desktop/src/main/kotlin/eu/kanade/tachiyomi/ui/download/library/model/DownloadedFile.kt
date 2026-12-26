package eu.kanade.tachiyomi.ui.download.library.model

/**
 * Pure JVM downloaded file metadata matching Android's `ui.download.library.model.DownloadedFile`.
 */
data class DownloadedFile(
    val filePath: String,
    val fileName: String,
    val bytes: Long,
    val modifiedAt: Long = 0L,
    val pageCount: Int? = null,
)
