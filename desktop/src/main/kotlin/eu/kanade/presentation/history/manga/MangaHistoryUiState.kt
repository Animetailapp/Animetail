package eu.kanade.presentation.history.manga

import com.animetail.desktop.data.HistoryItem
import eu.kanade.presentation.history.anime.HistoryDayGroup

/**
 * Desktop counterpart of Android `MangaHistoryScreenModelStateProvider.kt`.
 */
data class MangaHistoryUiState(
    val searchQuery: String = "",
    val groups: List<HistoryDayGroup> = emptyList(),
    val pendingDelete: HistoryItem? = null,
    val showClearAll: Boolean = false,
) {
    val isEmpty: Boolean get() = groups.isEmpty()
}
