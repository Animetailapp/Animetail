package eu.kanade.tachiyomi.ui.home

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HomeFeedState(
    val continueWatching: List<HistoryItem> = emptyList(),
    val recentAnimeUpdates: List<UpdateEntryItem> = emptyList(),
    val recentMangaUpdates: List<UpdateEntryItem> = emptyList(),
    val isRefreshing: Boolean = false,
)

class HomeFeedScreenModel(
    private val db: DesktopDatabase,
) {
    private val _state = MutableStateFlow(HomeFeedState())
    val state: StateFlow<HomeFeedState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = HomeFeedState(
            continueWatching = db.getHistory(limit = 20),
            recentAnimeUpdates = db.getRecentUpdates(MediaType.ANIME, limit = 20),
            recentMangaUpdates = db.getRecentUpdates(MediaType.MANGA, limit = 20),
            isRefreshing = false,
        )
    }
}
