package eu.kanade.tachiyomi.ui.library.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AnimeLibraryState(
    val categories: List<CategoryItem> = emptyList(),
    val entries: List<MediaEntry> = emptyList(),
    val searchQuery: String = "",
    val selection: Set<Long> = emptySet(),
)

class AnimeLibraryViewModel(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) {
    private val _state = MutableStateFlow(AnimeLibraryState())
    val state: StateFlow<AnimeLibraryState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(query: String = _state.value.searchQuery) {
        val needle = query.trim().lowercase()
        val entries = sqlDelight.getLibraryEntries(MediaType.ANIME, extrasStore)
            .filter { needle.isEmpty() || it.title.lowercase().contains(needle) }
        _state.value = _state.value.copy(
            categories = sqlDelight.getCategories(MediaType.ANIME).filterNot { it.id == 0L && it.name.isBlank() },
            entries = entries,
            searchQuery = query,
        )
    }

    fun toggleSelection(entryId: Long) {
        val current = _state.value.selection
        val next = if (entryId in current) current - entryId else current + entryId
        _state.value = _state.value.copy(selection = next)
    }

    fun clearSelection() {
        _state.value = _state.value.copy(selection = emptySet())
    }
}
