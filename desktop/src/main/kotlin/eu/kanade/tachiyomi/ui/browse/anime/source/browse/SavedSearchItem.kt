package eu.kanade.tachiyomi.ui.browse.anime.source.browse

import com.animetail.desktop.data.FeedSavedSearchItem

data class SavedSearchItem(
    val id: Long,
    val name: String,
    val query: String,
    val sourceId: Long,
) {
    companion object {
        fun fromFeedItem(item: FeedSavedSearchItem): SavedSearchItem = SavedSearchItem(
            id = item.id,
            name = item.name,
            query = item.query,
            sourceId = item.sourceId,
        )
    }
}
