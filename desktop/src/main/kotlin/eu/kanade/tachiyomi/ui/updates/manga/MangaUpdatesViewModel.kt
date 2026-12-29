package eu.kanade.tachiyomi.ui.updates.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MangaUpdatesState(
    val items: List<UpdateEntryItem> = emptyList(),
    val selection: Set<Long> = emptySet(),
    val isRefreshing: Boolean = false,
)

class MangaUpdatesViewModel(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) {
    private val _state = MutableStateFlow(MangaUpdatesState())
    val state: StateFlow<MangaUpdatesState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(limit: Int = 200) {
        _state.value = _state.value.copy(
            items = sqlDelight.getRecentUpdates(MediaType.MANGA, limit = limit, extrasStore = extrasStore),
            isRefreshing = false,
        )
    }

    fun toggleSelection(itemId: Long) {
        val current = _state.value.selection
        val next = if (itemId in current) current - itemId else current + itemId
        _state.value = _state.value.copy(selection = next)
    }

    fun selectAll() {
        _state.value = _state.value.copy(selection = _state.value.items.map { it.itemId }.toSet())
    }

    fun invertSelection() {
        val allIds = _state.value.items.map { it.itemId }.toSet()
        _state.value = _state.value.copy(selection = allIds - _state.value.selection)
    }

    fun clearSelection() {
        _state.value = _state.value.copy(selection = emptySet())
    }
}
