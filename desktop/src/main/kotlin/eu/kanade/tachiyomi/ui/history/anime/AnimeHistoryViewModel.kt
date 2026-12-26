package eu.kanade.tachiyomi.ui.history.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AnimeHistoryState(
    val searchQuery: String = "",
    val items: List<HistoryItem> = emptyList(),
)

class AnimeHistoryViewModel(
    private val db: DesktopDatabase,
) {
    private val _state = MutableStateFlow(AnimeHistoryState())
    val state: StateFlow<AnimeHistoryState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(query: String = _state.value.searchQuery) {
        val needle = query.trim().lowercase()
        val entries = db.getHistory(limit = 200)
            .filter { it.mediaType == MediaType.ANIME }
            .filter { needle.isEmpty() || it.entryTitle.lowercase().contains(needle) }
        _state.value = AnimeHistoryState(searchQuery = query, items = entries)
    }

    fun updateSearchQuery(query: String) {
        refresh(query)
    }

    fun removeHistory(historyId: Long) {
        db.deleteHistoryItem(historyId)
        refresh()
    }

    fun removeAll() {
        db.clearHistory()
        refresh()
    }
}
