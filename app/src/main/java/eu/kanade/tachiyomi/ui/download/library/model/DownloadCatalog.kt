package eu.kanade.tachiyomi.ui.download.library.model

/** Every downloaded title of one media type, with the sizes measured so far. */
internal data class DownloadCatalog(
    val titles: List<DownloadedTitle>,
    val volume: DownloadVolume?,
    val measuring: Boolean,
    val measuredCount: Int = 0,
    val totalCount: Int = 0,
) {
    val progress: String get() = "$measuredCount/$totalCount"
}

internal data class DownloadVolume(val path: String, val availableBytes: Long?, val totalBytes: Long?)
