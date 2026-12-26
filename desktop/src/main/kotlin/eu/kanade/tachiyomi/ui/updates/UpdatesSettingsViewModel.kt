package eu.kanade.tachiyomi.ui.updates

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UpdatesSettingsState(
    val filterDownloaded: Int = 0,
    val filterUnread: Int = 0,
    val filterStarted: Int = 0,
    val filterBookmarked: Int = 0,
    val excludedCategories: Set<Long> = emptySet(),
    val includedCategories: Set<Long> = emptySet(),
)

class UpdatesSettingsViewModel {
    private val _state = MutableStateFlow(UpdatesSettingsState())
    val state: StateFlow<UpdatesSettingsState> = _state.asStateFlow()

    fun setFilterDownloaded(value: Int) {
        _state.update { it.copy(filterDownloaded = value) }
    }

    fun setFilterUnread(value: Int) {
        _state.update { it.copy(filterUnread = value) }
    }

    fun setFilterStarted(value: Int) {
        _state.update { it.copy(filterStarted = value) }
    }

    fun setFilterBookmarked(value: Int) {
        _state.update { it.copy(filterBookmarked = value) }
    }

    fun setCategories(included: Set<Long>, excluded: Set<Long>) {
        _state.update { it.copy(includedCategories = included, excludedCategories = excluded) }
    }
}
