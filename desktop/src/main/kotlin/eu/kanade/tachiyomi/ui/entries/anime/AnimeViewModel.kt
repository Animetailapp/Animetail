package eu.kanade.tachiyomi.ui.entries.anime

import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.data.setFavoriteByEntry
import com.animetail.desktop.ui.DesktopAppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AnimeScreenState(
    val entry: MediaEntry,
    val episodes: List<EpisodeItem> = emptyList(),
    val isRefreshing: Boolean = false,
)

class AnimeViewModel(
    private val appState: DesktopAppState,
    initialEntry: MediaEntry,
) {
    private val _state = MutableStateFlow(AnimeScreenState(entry = initialEntry))
    val state: StateFlow<AnimeScreenState> = _state.asStateFlow()

    fun loadEpisodes() {
        val list = appState.sqlDelight.getEpisodeItems(state.value.entry.id)
        _state.value = _state.value.copy(episodes = list)
    }

    fun toggleFavorite() {
        val cur = _state.value.entry
        val next = !cur.favorite
        appState.sqlDelight.setFavoriteByEntry(cur, next)
        _state.value = _state.value.copy(entry = cur.copy(favorite = next))
    }

    fun markEpisodeSeen(episodeId: Long, seen: Boolean) {
        appState.sqlDelight.updateEpisodeById(episodeId, seen = seen)
        loadEpisodes()
    }
}
