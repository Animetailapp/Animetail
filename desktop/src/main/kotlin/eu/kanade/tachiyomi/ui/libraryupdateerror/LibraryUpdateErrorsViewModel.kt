package eu.kanade.tachiyomi.ui.libraryupdateerror

import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.i18n.LocaleManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LibraryUpdateErrorsUiState(
    val groups: List<LibraryUpdateErrorGroup> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
) {
    val listedEntries: List<ListedEntry> = buildListedEntries(groups)
    val totalCount: Int = groups.sumOf { it.count }
}

class LibraryUpdateErrorsViewModel(
    private val extrasStore: DesktopExtrasStore,
) {
    private val _state = MutableStateFlow(LibraryUpdateErrorsUiState())
    val state: StateFlow<LibraryUpdateErrorsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val fallback = LocaleManager.trOrDefault("unknown_error", "Unknown error")
        val grouped = extrasStore.getLibraryUpdateErrors()
            .groupBy { it.message.ifBlank { fallback } }
            .map { (msg, items) -> LibraryUpdateErrorGroup(message = msg, items = items) }
        _state.update { current ->
            val validIds = grouped.flatMap { g -> g.items.map { it.id } }.toSet()
            current.copy(
                groups = grouped,
                selectedIds = current.selectedIds.intersect(validIds),
            )
        }
    }

    fun toggleSelected(errorId: Long) {
        _state.update { current ->
            val next = if (errorId in current.selectedIds) {
                current.selectedIds - errorId
            } else {
                current.selectedIds + errorId
            }
            current.copy(selectedIds = next)
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selectedIds = emptySet()) }
    }

    fun selectAll() {
        _state.update { current ->
            val all = current.groups.flatMap { g -> g.items.map { it.id } }.toSet()
            current.copy(selectedIds = all)
        }
    }

    fun clearAll() {
        extrasStore.clearLibraryUpdateErrors()
        refresh()
    }
}
