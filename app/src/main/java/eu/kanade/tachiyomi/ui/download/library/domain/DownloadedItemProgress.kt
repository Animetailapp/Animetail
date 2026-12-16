package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem

/** How far into the video the item was left, or null when it isn't being resumed or its duration is unknown. */
internal fun DownloadedItem.videoProgress(duration: Long?): Float? =
    duration?.takeIf { started && !finished && it > 0 }?.let { (position.toFloat() / it).coerceIn(0f, 1f) }
