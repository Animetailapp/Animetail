package eu.kanade.tachiyomi.ui.entries.manga

import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.setFavoriteByEntry
import com.animetail.desktop.ui.DesktopAppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MangaScreenState(
    val entry: MediaEntry,
    val chapters: List<ChapterItem> = emptyList(),
    val isRefreshing: Boolean = false,
)

class MangaViewModel(
    private val appState: DesktopAppState,
    initialEntry: MediaEntry,
) {
    private val _state = MutableStateFlow(MangaScreenState(entry = initialEntry))
    val state: StateFlow<MangaScreenState> = _state.asStateFlow()

    fun loadChapters() {
        val list = appState.sqlDelight.getChapterItems(state.value.entry.id)
        _state.value = _state.value.copy(chapters = list)
    }

    fun toggleFavorite() {
        val cur = _state.value.entry
        val next = !cur.favorite
        appState.sqlDelight.setFavoriteByEntry(cur, next)
        _state.value = _state.value.copy(entry = cur.copy(favorite = next))
    }

    fun markChapterRead(chapterId: Long, read: Boolean) {
        appState.sqlDelight.updateChapterById(chapterId, read = read)
        loadChapters()
    }
}
