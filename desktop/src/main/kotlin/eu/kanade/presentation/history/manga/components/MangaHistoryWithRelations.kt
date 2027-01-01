package eu.kanade.presentation.history.manga.components

import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType

/**
 * Desktop counterpart of Android `MangaHistoryWithRelationsProvider.kt` structuring history items with media metadata.
 */
data class MangaHistoryWithRelations(
    val history: HistoryItem,
    val displayTitle: String,
    val displayCover: String?,
    val inLibrary: Boolean,
) {
    val isManga: Boolean get() = history.mediaType == MediaType.MANGA
}
