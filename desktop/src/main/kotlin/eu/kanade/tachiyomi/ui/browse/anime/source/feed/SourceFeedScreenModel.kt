package eu.kanade.tachiyomi.ui.browse.anime.source.feed

import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.ui.DesktopAppState

class SourceFeedScreenModel(
    private val appState: DesktopAppState,
    private val source: DesktopSourceDescriptor,
) {
    fun getSavedFeeds(): List<FeedSavedSearchItem> =
        appState.extrasStore.getFeedItems().filter { it.sourceId == source.id && it.mediaType == source.mediaType }

    fun deleteFeed(id: Long) {
        appState.extrasStore.deleteFeedItem(id)
    }
}
