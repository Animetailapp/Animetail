package eu.kanade.tachiyomi.ui.history.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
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
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) {
    private val _state = MutableStateFlow(AnimeHistoryState())
    val state: StateFlow<AnimeHistoryState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(query: String = _state.value.searchQuery) {
        val needle = query.trim().lowercase()
        val entries = sqlDelight.getHistory(
            mediaType = MediaType.ANIME,
            limit = 200,
            extrasStore = extrasStore,
        ).filter { needle.isEmpty() || it.entryTitle.lowercase().contains(needle) }
        _state.value = AnimeHistoryState(searchQuery = query, items = entries)
    }

    fun updateSearchQuery(query: String) {
        refresh(query)
    }

    fun removeHistory(historyId: Long) {
        sqlDelight.resetHistoryById(MediaType.ANIME, historyId)
        refresh()
    }

    fun removeAll() {
        sqlDelight.deleteAllHistory(MediaType.ANIME)
        refresh()
    }
}
