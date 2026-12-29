package tachiyomi.data.source.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.anime.model.SavedSearch
import tachiyomi.domain.source.anime.repository.SavedSearchRepository

class SavedSearchRepositoryImpl(
    private val extras: DesktopExtrasStore,
) : SavedSearchRepository {

    constructor(db: DesktopDatabase) : this(db.extrasStore)

    override suspend fun getById(savedSearchId: Long): SavedSearch? =
        extras.getFeedItems().firstOrNull { it.id == savedSearchId }?.toDomain()

    override suspend fun getBySourceId(sourceId: Long): List<SavedSearch> =
        extras.getFeedItems().filter { it.sourceId == sourceId }.map { it.toDomain() }

    override fun getBySourceIdAsFlow(sourceId: Long): Flow<List<SavedSearch>> =
        extras.changes.map { getBySourceId(sourceId) }

    override suspend fun delete(savedSearchId: Long) {
        extras.deleteFeedItem(savedSearchId)
    }

    override suspend fun insert(savedSearch: SavedSearch): Long =
        extras.upsertFeedItem(
            FeedSavedSearchItem(
                id = if (savedSearch.id > 0L) savedSearch.id else 0L,
                mediaType = MediaType.ANIME,
                sourceId = savedSearch.source,
                name = savedSearch.name,
                query = savedSearch.query.orEmpty(),
                filtersJson = savedSearch.filtersJson.orEmpty(),
            ),
        )

    override suspend fun insertAll(savedSearch: List<SavedSearch>) {
        savedSearch.forEach { insert(it) }
    }

    private fun FeedSavedSearchItem.toDomain() = SavedSearchMapper.map(
        id = id,
        source = sourceId,
        name = name,
        query = query,
        filtersJson = filtersJson,
    )
}
