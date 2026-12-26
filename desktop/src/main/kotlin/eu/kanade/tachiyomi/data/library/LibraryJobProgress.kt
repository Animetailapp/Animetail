package eu.kanade.tachiyomi.data.library

import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Desktop counterpart of Android `LibraryJobProgress.kt`: tracks active update progress and nothing-due events.
 */
data class LibraryJobState(
    val isRunning: Boolean = false,
    val mediaType: MediaType? = null,
    val current: Int = 0,
    val total: Int = 0,
    val currentTitle: String = "",
    val skippedByReleasePeriod: Int = 0,
    val errorsCount: Int = 0,
)

class LibraryJobProgress {
    private val _state = MutableStateFlow(LibraryJobState())
    val state: StateFlow<LibraryJobState> = _state.asStateFlow()

    private val _nothingDue = MutableStateFlow<MediaType?>(null)
    val nothingDue: StateFlow<MediaType?> = _nothingDue.asStateFlow()

    fun update(state: LibraryJobState) {
        _state.value = state
    }

    fun emitNothingDue(mediaType: MediaType?) {
        _nothingDue.value = mediaType
    }

    fun clearNothingDue() {
        _nothingDue.value = null
    }
}
