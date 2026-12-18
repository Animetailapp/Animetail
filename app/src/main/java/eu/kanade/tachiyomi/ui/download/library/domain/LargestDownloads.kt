package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle

/**
 * Size from which a download counts as large: Android's size formatter starts writing gigabytes
 * at 900 MB ("0.90 GB"), so everything listed reads as about a gigabyte or more.
 */
internal const val LARGE_DOWNLOAD_BYTES = 900_000_000L

private const val FALLBACK_COUNT = 3

/**
 * Titles taking [LARGE_DOWNLOAD_BYTES] or more, biggest first. When none is that large the
 * [FALLBACK_COUNT] biggest are returned instead, so the storage details still point somewhere.
 * Titles sharing a folder are counted once.
 */
internal fun largestDownloads(titles: List<DownloadedTitle>): List<DownloadedTitle> {
    val bySize = titles.filter { (it.bytes ?: 0) > 0 }
        .sortedByDescending { it.bytes }
        .distinctBy { it.folderUri ?: it.id }
    return bySize.filter { it.bytes!! >= LARGE_DOWNLOAD_BYTES }
        .ifEmpty { bySize.take(FALLBACK_COUNT) }
}
