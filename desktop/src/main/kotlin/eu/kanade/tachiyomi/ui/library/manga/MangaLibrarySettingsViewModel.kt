package eu.kanade.tachiyomi.ui.library.manga

import tachiyomi.domain.library.manga.model.MangaLibrarySort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MangaLibrarySettingsState(
    val sortMode: MangaLibrarySort.Type = MangaLibrarySort.Type.Alphabetical,
    val ascending: Boolean = true,
    val columns: Int = 0,
    val showDownloadedBadge: Boolean = true,
    val showUnreadBadge: Boolean = true,
)

class MangaLibrarySettingsViewModel {
    private val _state = MutableStateFlow(MangaLibrarySettingsState())
    val state: StateFlow<MangaLibrarySettingsState> = _state.asStateFlow()

    fun setSort(mode: MangaLibrarySort.Type, ascending: Boolean) {
        _state.update { it.copy(sortMode = mode, ascending = ascending) }
    }

    fun setColumns(columns: Int) {
        _state.update { it.copy(columns = columns.coerceIn(0, 10)) }
    }
}
