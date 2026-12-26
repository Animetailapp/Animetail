package eu.kanade.tachiyomi.ui.download.library.model

/**
 * Pure JVM storage volume descriptor matching Android's `DownloadVolume`.
 */
data class DownloadVolume(
    val path: String,
    val totalBytes: Long?,
    val availableBytes: Long?,
)

/**
 * Pure JVM download catalog snapshot matching Android's `DownloadCatalog`.
 */
data class DownloadCatalog(
    val titles: List<DownloadedTitle> = emptyList(),
    val volume: DownloadVolume? = null,
    val measuring: Boolean = false,
)
