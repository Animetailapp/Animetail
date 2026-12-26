package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume

data class DownloadStorageUsage(
    val downloads: Long?,
    val otherUsed: Long,
    val free: Long,
) {
    val used: Long get() = otherUsed + (downloads ?: 0L)
}

/** Splits the volume into downloads, other usage, and free space; null when numbers are unusable. */
fun storageUsage(volume: DownloadVolume?, occupied: Long?): DownloadStorageUsage? {
    val total = volume?.totalBytes?.takeIf { it > 0L } ?: return null
    val free = volume.availableBytes?.takeIf { it in 0L..total } ?: return null
    val used = total - free
    val downloads = occupied?.takeIf { it in 0L..used }
    return DownloadStorageUsage(downloads, used - (downloads ?: 0L), free)
}
