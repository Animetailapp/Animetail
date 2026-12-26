package eu.kanade.tachiyomi.ui.library.anime

import tachiyomi.domain.library.anime.model.AnimeLibrarySort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AnimeLibrarySettingsState(
    val sortMode: AnimeLibrarySort.Type = AnimeLibrarySort.Type.Alphabetical,
    val ascending: Boolean = true,
    val columns: Int = 0,
    val showDownloadedBadge: Boolean = true,
    val showUnseenBadge: Boolean = true,
)

class AnimeLibrarySettingsViewModel {
    private val _state = MutableStateFlow(AnimeLibrarySettingsState())
    val state: StateFlow<AnimeLibrarySettingsState> = _state.asStateFlow()

    fun setSort(mode: AnimeLibrarySort.Type, ascending: Boolean) {
        _state.update { it.copy(sortMode = mode, ascending = ascending) }
    }

    fun setColumns(columns: Int) {
        _state.update { it.copy(columns = columns.coerceIn(0, 10)) }
    }
}
