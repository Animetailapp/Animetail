package eu.kanade.tachiyomi.ui.deeplink.anime

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface DeepLinkAnimeState {
    data object Loading : DeepLinkAnimeState
    data class Resolved(val entryId: Long) : DeepLinkAnimeState
    data class Search(val query: String) : DeepLinkAnimeState
    data object NotFound : DeepLinkAnimeState
}

class DeepLinkAnimeScreenModel(
    private val appState: DesktopAppState,
) {
    private val _state = MutableStateFlow<DeepLinkAnimeState>(DeepLinkAnimeState.Loading)
    val state: StateFlow<DeepLinkAnimeState> = _state.asStateFlow()

    fun resolve(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _state.value = DeepLinkAnimeState.NotFound
            return
        }
        val byId = trimmed.toLongOrNull()?.let {
            appState.sqlDelight.getEntryById(it, MediaType.ANIME, appState.extrasStore)
        }
        if (byId != null && byId.mediaType == MediaType.ANIME) {
            _state.value = DeepLinkAnimeState.Resolved(byId.id)
            appState.push(DesktopRoute.Detail(byId))
            return
        }
        val match = appState.sqlDelight.getLibraryEntries(MediaType.ANIME, appState.extrasStore)
            .firstOrNull { it.effectiveTitle.equals(trimmed, ignoreCase = true) }
        if (match != null) {
            _state.value = DeepLinkAnimeState.Resolved(match.id)
            appState.push(DesktopRoute.Detail(match))
        } else {
            _state.value = DeepLinkAnimeState.Search(trimmed)
        }
    }
}
