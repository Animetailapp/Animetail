package eu.kanade.tachiyomi.ui.home

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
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
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) {
    private val _state = MutableStateFlow(HomeFeedState())
    val state: StateFlow<HomeFeedState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = HomeFeedState(
            continueWatching = sqlDelight.getHistory(limit = 20, extrasStore = extrasStore),
            recentAnimeUpdates = sqlDelight.getRecentUpdates(MediaType.ANIME, limit = 20, extrasStore = extrasStore),
            recentMangaUpdates = sqlDelight.getRecentUpdates(MediaType.MANGA, limit = 20, extrasStore = extrasStore),
            isRefreshing = false,
        )
    }
}
