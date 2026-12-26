package eu.kanade.tachiyomi.ui.player.cast.direct

import eu.kanade.tachiyomi.ui.player.cast.direct.ui.DirectCastUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM desktop session host matching Android's `DirectCastActivity`.
 */
class DirectCastActivity {
    private val _uiState = MutableStateFlow(DirectCastUiState())
    val uiState: StateFlow<DirectCastUiState> = _uiState.asStateFlow()

    fun updateState(state: DirectCastUiState) {
        _uiState.value = state
    }

    fun close() {
        _uiState.value = DirectCastUiState()
    }
}
