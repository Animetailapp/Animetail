package eu.kanade.tachiyomi.ui.entries.manga

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.updateCustomCover
import com.animetail.desktop.ui.DesktopAppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MangaCoverState(
    val coverUrl: String? = null,
    val isCustomCover: Boolean = false,
)

class MangaCoverViewModel(
    private val appState: DesktopAppState,
    private val entry: MediaEntry,
) {
    private val _state = MutableStateFlow(
        MangaCoverState(
            coverUrl = entry.effectiveCoverUrl,
            isCustomCover = !entry.customCoverPath.isNullOrBlank(),
        ),
    )
    val state: StateFlow<MangaCoverState> = _state.asStateFlow()

    fun setCustomCover(url: String) {
        appState.sqlDelight.updateCustomCover(entry, url, appState.extrasStore)
        _state.value = _state.value.copy(coverUrl = url, isCustomCover = true)
    }

    fun resetCustomCover() {
        appState.sqlDelight.updateCustomCover(entry, null, appState.extrasStore)
        _state.value = _state.value.copy(coverUrl = entry.thumbnailUrl, isCustomCover = false)
    }
}
