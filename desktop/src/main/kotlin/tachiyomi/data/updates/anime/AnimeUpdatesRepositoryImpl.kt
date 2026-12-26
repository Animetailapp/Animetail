package tachiyomi.data.updates.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.updates.anime.model.AnimeUpdatesWithRelations
import tachiyomi.domain.updates.anime.repository.AnimeUpdatesRepository

class AnimeUpdatesRepositoryImpl(
    private val db: DesktopDatabase,
) : AnimeUpdatesRepository {

    override suspend fun awaitWithSeen(seen: Boolean, after: Long, limit: Long): List<AnimeUpdatesWithRelations> =
        query(after, limit).filter { it.seen == seen }

    override fun subscribeAllAnimeUpdates(after: Long, limit: Long): Flow<List<AnimeUpdatesWithRelations>> =
        db.changes.map { query(after, limit) }

    override fun subscribeWithSeen(seen: Boolean, after: Long, limit: Long): Flow<List<AnimeUpdatesWithRelations>> =
        db.changes.map { query(after, limit).filter { it.seen == seen } }

    private fun query(after: Long, limit: Long): List<AnimeUpdatesWithRelations> =
        db.getRecentUpdates(MediaType.ANIME, limit = limit.toInt())
            .filter { it.dateFetch >= after }
            .map { u ->
                val entry = db.getEntryById(u.entryId)
                AnimeUpdatesWithRelations(
                    animeId = u.entryId,
                    animeTitle = u.entryTitle,
                    episodeId = u.itemId,
                    episodeName = u.itemName,
                    scanlator = u.scanlator,
                    episodeUrl = u.itemUrl,
                    seen = u.completed,
                    bookmark = u.bookmark,
                    fillermark = false,
                    lastSecondSeen = u.lastSecondOrPage,
                    totalSeconds = u.totalSeconds,
                    sourceId = u.sourceId,
                    dateFetch = u.dateFetch,
                    coverData = AnimeCover(
                        animeId = u.entryId,
                        sourceId = u.sourceId,
                        isAnimeFavorite = entry?.favorite ?: false,
                        url = u.thumbnailUrl,
                        lastModified = entry?.lastModifiedAt ?: 0L,
                    ),
                )
            }
}
