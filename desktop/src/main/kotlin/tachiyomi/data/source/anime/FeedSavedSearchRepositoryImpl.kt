package tachiyomi.data.source.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.anime.model.FeedSavedSearch
import tachiyomi.domain.source.anime.model.FeedSavedSearchUpdate
import tachiyomi.domain.source.anime.model.SavedSearch
import tachiyomi.domain.source.anime.repository.FeedSavedSearchRepository

class FeedSavedSearchRepositoryImpl(
    private val extras: DesktopExtrasStore,
) : FeedSavedSearchRepository {

    constructor(db: DesktopDatabase) : this(db.extrasStore)

    override suspend fun getGlobal(): List<FeedSavedSearch> =
        extras.getFeedItems().filter { it.global }.map { it.toFeed() }

    override fun getGlobalAsFlow(): Flow<List<FeedSavedSearch>> =
        extras.changes.map { getGlobal() }

    override suspend fun getGlobalFeedSavedSearch(): List<SavedSearch> =
        extras.getFeedItems().filter { it.global }.map { it.toSavedSearch() }

    override suspend fun countGlobal(): Long = getGlobal().size.toLong()

    override suspend fun getBySourceId(sourceId: Long): List<FeedSavedSearch> =
        extras.getFeedItems().filter { it.sourceId == sourceId }.map { it.toFeed() }

    override fun getBySourceIdAsFlow(sourceId: Long): Flow<List<FeedSavedSearch>> =
        extras.changes.map { getBySourceId(sourceId) }

    override suspend fun getBySourceIdFeedSavedSearch(sourceId: Long): List<SavedSearch> =
        extras.getFeedItems().filter { it.sourceId == sourceId }.map { it.toSavedSearch() }

    override suspend fun countBySourceId(sourceId: Long): Long = getBySourceId(sourceId).size.toLong()

    override suspend fun delete(feedSavedSearchId: Long) {
        extras.deleteFeedItem(feedSavedSearchId)
    }

    override suspend fun insert(feedSavedSearch: FeedSavedSearch): Long =
        extras.upsertFeedItem(
            FeedSavedSearchItem(
                id = if (feedSavedSearch.id > 0L) feedSavedSearch.id else 0L,
                mediaType = MediaType.ANIME,
                sourceId = feedSavedSearch.source,
                name = "",
                global = feedSavedSearch.global,
                sortOrder = feedSavedSearch.feedOrder.toInt(),
            ),
        )

    override suspend fun insertAll(feedSavedSearch: List<FeedSavedSearch>) {
        feedSavedSearch.forEach { insert(it) }
    }

    override suspend fun updatePartial(update: FeedSavedSearchUpdate) {
        val current = extras.getFeedItems().firstOrNull { it.id == update.id } ?: return
        extras.upsertFeedItem(
            current.copy(
                sourceId = update.source ?: current.sourceId,
                global = update.global ?: current.global,
                sortOrder = update.feedOrder?.toInt() ?: current.sortOrder,
            ),
        )
    }

    override suspend fun updatePartial(updates: List<FeedSavedSearchUpdate>) {
        updates.forEach { updatePartial(it) }
    }

    private fun FeedSavedSearchItem.toFeed() = FeedSavedSearchMapper.map(
        id = id,
        source = sourceId,
        savedSearch = id,
        global = global,
        feedOrder = sortOrder.toLong(),
    )

    private fun FeedSavedSearchItem.toSavedSearch() = SavedSearchMapper.map(
        id = id,
        source = sourceId,
        name = name,
        query = query,
        filtersJson = filtersJson,
    )
}
