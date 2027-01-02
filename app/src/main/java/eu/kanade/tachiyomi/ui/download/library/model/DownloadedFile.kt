package eu.kanade.tachiyomi.ui.download.library.model

import android.net.Uri

internal data class DownloadedFiles(
    val bytes: Long,
    val byName: Map<String, DownloadedFile>,
    val latestModifiedAt: Long,
)

internal data class DownloadedFile(
    val bytes: Long,
    val modifiedAt: Long,
    val videoUri: Uri?,
    val archiveUri: Uri?,
    val fileName: String,
    val filePath: String,
    val pageCount: Int?,
    val firstPageUri: Uri?,
    /** Size of the original video kept next to a converted episode, if there is one. */
    val keptOriginalBytes: Long? = null,
)
