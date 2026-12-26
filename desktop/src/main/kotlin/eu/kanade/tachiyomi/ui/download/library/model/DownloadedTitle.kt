package eu.kanade.tachiyomi.ui.download.library.model

/**
 * Pure JVM downloaded title model matching Android's `ui.download.library.model.DownloadedTitle`.
 */
data class DownloadedTitle(
    val id: Long,
    val title: String,
    val sourceId: Long,
    val sourceName: String,
    val cover: Any? = null,
    val backdrop: Any? = null,
    val count: Int = 0,
    val bytes: Long? = null,
    val inLibrary: Boolean = true,
    val latestModifiedAt: Long = 0L,
    val folderUri: String? = null,
)

/**
 * Pure JVM downloaded item (episode or chapter) model matching Android's `ui.download.library.model.DownloadedItem`.
 */
data class DownloadedItem(
    val id: Long,
    val name: String,
    val number: Double? = null,
    val sourceOrder: Int = 0,
    val scanlator: String? = null,
    val file: DownloadedFile? = null,
    val durationMs: Long? = null,
    val position: Long = 0L,
    val started: Boolean = false,
    val finished: Boolean = false,
    val bookmarked: Boolean = false,
    val previewUrl: String? = null,
)

/**
 * Pure JVM downloaded title details aggregate matching Android's `DownloadedTitleDetails`.
 */
data class DownloadedTitleDetails(
    val title: DownloadedTitle,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val items: List<DownloadedItem> = emptyList(),
)
