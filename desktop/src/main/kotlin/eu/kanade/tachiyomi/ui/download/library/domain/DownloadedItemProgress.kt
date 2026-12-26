package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem

/** How far into the video the item was left, or null when not resuming or duration is unknown. */
fun DownloadedItem.videoProgress(duration: Long?): Float? =
    duration?.takeIf { started && !finished && it > 0L }?.let { (position.toFloat() / it).coerceIn(0f, 1f) }

/** How far into the chapter the item was left, or null when not resuming or page count is unknown. */
fun DownloadedItem.chapterProgress(pageCount: Int?): Float? =
    pageCount?.takeIf { started && !finished && it > 0 }?.let {
        val currentPage = position.coerceAtMost(it - 1L) + 1L
        currentPage.toFloat() / it
    }
