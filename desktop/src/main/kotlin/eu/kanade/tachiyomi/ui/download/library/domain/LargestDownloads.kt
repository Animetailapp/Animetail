package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle

const val LARGE_DOWNLOAD_BYTES = 900_000_000L
private const val FALLBACK_COUNT = 3

/**
 * Titles taking [LARGE_DOWNLOAD_BYTES] or more, biggest first. Falls back to the top [FALLBACK_COUNT]
 * when none reaches that threshold.
 */
fun largestDownloads(titles: List<DownloadedTitle>): List<DownloadedTitle> {
    val bySize = titles.filter { (it.bytes ?: 0L) > 0L }
        .sortedByDescending { it.bytes }
        .distinctBy { it.folderUri ?: it.id }
    return bySize.filter { (it.bytes ?: 0L) >= LARGE_DOWNLOAD_BYTES }
        .ifEmpty { bySize.take(FALLBACK_COUNT) }
}
