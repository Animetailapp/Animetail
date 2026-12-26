package eu.kanade.tachiyomi.ui.browse.manga.source.browse

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BrowseMangaSourceState(
    val entries: List<MediaEntry> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

class BrowseMangaSourceViewModel(
    private val extensionManager: ExtensionManager,
    private val source: DesktopSourceDescriptor,
) {
    private val _state = MutableStateFlow(BrowseMangaSourceState())
    val state: StateFlow<BrowseMangaSourceState> = _state.asStateFlow()

    suspend fun loadPopular(page: Int = 1) {
        _state.value = _state.value.copy(isLoading = true, error = null)
        runCatching { extensionManager.fetchPopular(source, page) }
            .onSuccess { res -> _state.value = _state.value.copy(entries = res.entries, isLoading = false) }
            .onFailure { err -> _state.value = _state.value.copy(error = err.message, isLoading = false) }
    }

    suspend fun search(query: String, page: Int = 1) {
        _state.value = _state.value.copy(query = query, isLoading = true, error = null)
        runCatching { extensionManager.search(source, query, page) }
            .onSuccess { res -> _state.value = _state.value.copy(entries = res.entries, isLoading = false) }
            .onFailure { err -> _state.value = _state.value.copy(error = err.message, isLoading = false) }
    }
}
