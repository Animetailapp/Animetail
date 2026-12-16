package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume

internal data class DownloadStorageUsage(val downloads: Long?, val otherUsed: Long, val free: Long) {
    val used get() = otherUsed + (downloads ?: 0L)
}

/** Splits the volume into downloads, other usage and free space; null when the volume reports unusable numbers. */
internal fun storageUsage(volume: DownloadVolume?, occupied: Long?): DownloadStorageUsage? {
    val total = volume?.totalBytes?.takeIf { it > 0L } ?: return null
    val free = volume.availableBytes?.takeIf { it in 0L..total } ?: return null
    val used = total - free
    val downloads = occupied?.takeIf { it in 0L..used }
    return DownloadStorageUsage(downloads, used - (downloads ?: 0L), free)
}
