package eu.kanade.tachiyomi.ui.browse.feed

import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.ui.DesktopAppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class FeedScreenState(
    val items: List<FeedSavedSearchItem> = emptyList(),
    val isLoading: Boolean = false,
)

class FeedScreenModel(private val appState: DesktopAppState) {

    private val _state = MutableStateFlow(FeedScreenState())
    val state: StateFlow<FeedScreenState> = _state.asStateFlow()

    fun load() {
        _state.value = _state.value.copy(items = appState.extrasStore.getFeedItems())
    }

    fun delete(id: Long) {
        appState.extrasStore.deleteFeedItem(id)
        load()
    }

    fun reorder(ids: List<Long>) {
        appState.extrasStore.updateFeedItemOrder(ids)
        load()
    }
}
