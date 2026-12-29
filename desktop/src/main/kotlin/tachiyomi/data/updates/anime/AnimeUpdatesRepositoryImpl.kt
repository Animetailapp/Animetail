package tachiyomi.data.updates.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.updates.anime.model.AnimeUpdatesWithRelations
import tachiyomi.domain.updates.anime.repository.AnimeUpdatesRepository

class AnimeUpdatesRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) : AnimeUpdatesRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore)

    override suspend fun awaitWithSeen(seen: Boolean, after: Long, limit: Long): List<AnimeUpdatesWithRelations> =
        query(after, limit).filter { it.seen == seen }

    override fun subscribeAllAnimeUpdates(after: Long, limit: Long): Flow<List<AnimeUpdatesWithRelations>> =
        sqlDelight.changes.map { query(after, limit) }

    override fun subscribeWithSeen(seen: Boolean, after: Long, limit: Long): Flow<List<AnimeUpdatesWithRelations>> =
        sqlDelight.changes.map { query(after, limit).filter { it.seen == seen } }

    private fun query(after: Long, limit: Long): List<AnimeUpdatesWithRelations> {
        val updates = sqlDelight.getRecentUpdates(MediaType.ANIME, limit = limit.toInt(), extrasStore = extrasStore)
            .filter { it.dateFetch >= after }
        val animesById = sqlDelight.getFavoriteAnimeRows().associateBy { it._id }
        val epsByAnime = sqlDelight.getEpisodesByAnimeIds(updates.map { it.entryId }.distinct())
        return updates.map { u ->
            val anime = animesById[u.entryId]
            val fillermark = epsByAnime[u.entryId]?.firstOrNull { it._id == u.itemId }?.fillermark ?: false
            AnimeUpdatesWithRelations(
                animeId = u.entryId,
                animeTitle = u.entryTitle,
                episodeId = u.itemId,
                episodeName = u.itemName,
                scanlator = u.scanlator,
                episodeUrl = u.itemUrl,
                seen = u.completed,
                bookmark = u.bookmark,
                fillermark = fillermark,
                lastSecondSeen = u.lastSecondOrPage,
                totalSeconds = u.totalSeconds,
                sourceId = u.sourceId,
                dateFetch = u.dateFetch,
                coverData = AnimeCover(
                    animeId = u.entryId,
                    sourceId = u.sourceId,
                    isAnimeFavorite = anime?.favorite ?: false,
                    url = u.thumbnailUrl,
                    lastModified = anime?.cover_last_modified ?: 0L,
                ),
            )
        }
    }
}
