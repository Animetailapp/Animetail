package eu.kanade.tachiyomi.ui.history.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MangaHistoryState(
    val searchQuery: String = "",
    val items: List<HistoryItem> = emptyList(),
)

class MangaHistoryViewModel(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) {
    private val _state = MutableStateFlow(MangaHistoryState())
    val state: StateFlow<MangaHistoryState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(query: String = _state.value.searchQuery) {
        val needle = query.trim().lowercase()
        val entries = sqlDelight.getHistory(
            mediaType = MediaType.MANGA,
            limit = 200,
            extrasStore = extrasStore,
        ).filter { needle.isEmpty() || it.entryTitle.lowercase().contains(needle) }
        _state.value = MangaHistoryState(searchQuery = query, items = entries)
    }

    fun updateSearchQuery(query: String) {
        refresh(query)
    }

    fun removeHistory(historyId: Long) {
        sqlDelight.resetHistoryById(MediaType.MANGA, historyId)
        refresh()
    }

    fun removeAll() {
        sqlDelight.deleteAllHistory(MediaType.MANGA)
        refresh()
    }
}
