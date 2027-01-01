package eu.kanade.tachiyomi.ui.deeplink.manga

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface DeepLinkMangaState {
    data object Loading : DeepLinkMangaState
    data class Resolved(val entryId: Long) : DeepLinkMangaState
    data class Search(val query: String) : DeepLinkMangaState
    data object NotFound : DeepLinkMangaState
}

class DeepLinkMangaViewModel(
    private val appState: DesktopAppState,
) {
    private val _state = MutableStateFlow<DeepLinkMangaState>(DeepLinkMangaState.Loading)
    val state: StateFlow<DeepLinkMangaState> = _state.asStateFlow()

    fun resolve(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _state.value = DeepLinkMangaState.NotFound
            return
        }
        val byId = trimmed.toLongOrNull()?.let {
            appState.sqlDelight.getEntryById(it, MediaType.MANGA, appState.extrasStore)
        }
        if (byId != null && byId.mediaType == MediaType.MANGA) {
            _state.value = DeepLinkMangaState.Resolved(byId.id)
            appState.push(DesktopRoute.Detail(byId))
            return
        }
        val match = appState.sqlDelight.getLibraryEntries(MediaType.MANGA, appState.extrasStore)
            .firstOrNull { it.effectiveTitle.equals(trimmed, ignoreCase = true) }
        if (match != null) {
            _state.value = DeepLinkMangaState.Resolved(match.id)
            appState.push(DesktopRoute.Detail(match))
        } else {
            _state.value = DeepLinkMangaState.Search(trimmed)
        }
    }
}
