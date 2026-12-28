package tachiyomi.data.source.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.FeedSavedSearchItem
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.anime.model.SavedSearch
import tachiyomi.domain.source.anime.repository.SavedSearchRepository

class SavedSearchRepositoryImpl(
    private val db: DesktopDatabase,
) : SavedSearchRepository {

    override suspend fun getById(savedSearchId: Long): SavedSearch? =
        db.getFeedItems().firstOrNull { it.id == savedSearchId }?.toDomain()

    override suspend fun getBySourceId(sourceId: Long): List<SavedSearch> =
        db.getFeedItems().filter { it.sourceId == sourceId }.map { it.toDomain() }

    override fun getBySourceIdAsFlow(sourceId: Long): Flow<List<SavedSearch>> =
        db.changes.map { getBySourceId(sourceId) }

    override suspend fun delete(savedSearchId: Long) {
        db.deleteFeedItem(savedSearchId)
    }

    override suspend fun insert(savedSearch: SavedSearch): Long =
        db.upsertFeedItem(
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
