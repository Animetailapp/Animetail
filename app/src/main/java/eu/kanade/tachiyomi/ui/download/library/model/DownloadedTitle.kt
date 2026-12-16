package eu.kanade.tachiyomi.ui.download.library.model

import android.net.Uri
import tachiyomi.domain.entries.anime.model.Anime

/**
 * A title with downloads. [cover] is whatever Coil can load; [backdrop] is only set for anime, whose hero artwork
 * comes from the entry itself.
 */
internal data class DownloadedTitle(
    val id: Long,
    val title: String,
    val sourceId: Long,
    val sourceName: String,
    val inLibrary: Boolean,
    val cover: Any,
    val count: Int,
    val bytes: Long? = null,
    val folderUri: Uri? = null,
    val backdrop: Anime? = null,
    val latestModifiedAt: Long = 0L,
)

internal data class DownloadedTitleDetails(
    val title: DownloadedTitle,
    val items: List<DownloadedItem>,
    val description: String?,
    val genres: List<String>,
)

/** An episode or chapter that is downloaded, with where its progress stands. */
internal data class DownloadedItem(
    val id: Long,
    val sourceOrder: Long,
    val name: String,
    val scanlator: String?,
    val finished: Boolean,
    val bookmarked: Boolean,
    val position: Long,
    val durationMs: Long? = null,
    val previewUrl: String? = null,
    val number: Double? = null,
    val file: DownloadedFile?,
) {
    val started get() = position > 0
}
