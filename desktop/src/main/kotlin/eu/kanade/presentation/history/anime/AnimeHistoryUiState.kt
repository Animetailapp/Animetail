package eu.kanade.presentation.history.anime

import com.animetail.desktop.data.HistoryItem

/**
 * Desktop counterpart of Android `AnimeHistoryViewModelStateProvider.kt`.
 */
data class AnimeHistoryUiState(
    val searchQuery: String = "",
    val groups: List<HistoryDayGroup> = emptyList(),
    val pendingDelete: HistoryItem? = null,
    val showClearAll: Boolean = false,
) {
    val isEmpty: Boolean get() = groups.isEmpty()
}
