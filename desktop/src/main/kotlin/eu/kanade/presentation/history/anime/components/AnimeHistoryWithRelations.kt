package eu.kanade.presentation.history.anime.components

import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType

/**
 * Desktop counterpart of Android `AnimeHistoryWithRelationsProvider.kt` structuring history items with media metadata.
 */
data class AnimeHistoryWithRelations(
    val history: HistoryItem,
    val displayTitle: String,
    val displayCover: String?,
    val inLibrary: Boolean,
) {
    val isAnime: Boolean get() = history.mediaType == MediaType.ANIME
}
