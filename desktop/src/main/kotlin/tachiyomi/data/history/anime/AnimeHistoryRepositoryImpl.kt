package tachiyomi.data.history.anime

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.history.anime.model.AnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import java.util.Date

class AnimeHistoryRepositoryImpl(
    private val db: DesktopDatabase,
) : AnimeHistoryRepository {

    override fun getAnimeHistory(query: String): Flow<List<AnimeHistoryWithRelations>> =
        db.changes.map {
            val q = query.trim()
            db.getHistory(limit = 500)
                .filter { it.mediaType == MediaType.ANIME }
                .filter { q.isEmpty() || it.entryTitle.contains(q, ignoreCase = true) || it.itemName.contains(q, ignoreCase = true) }
                .map { item ->
                    val entry = db.getEntryById(item.entryId)
                    AnimeHistoryWithRelations(
                        id = item.id,
                        episodeId = item.itemId,
                        animeId = item.entryId,
                        title = item.entryTitle,
                        episodeNumber = db.getEpisodes(item.entryId).firstOrNull { it.id == item.itemId }?.episodeNumber ?: -1.0,
                        seenAt = Date(item.lastReadAt),
                        coverData = AnimeCover(
                            animeId = item.entryId,
                            sourceId = item.sourceId,
                            isAnimeFavorite = entry?.favorite ?: false,
                            url = item.thumbnailUrl,
                            lastModified = entry?.lastModifiedAt ?: 0L,
                        ),
                    )
                }
        }

    override suspend fun getLastAnimeHistory(): AnimeHistoryWithRelations? {
        val item = db.getHistory(limit = 50).firstOrNull { it.mediaType == MediaType.ANIME } ?: return null
        val entry = db.getEntryById(item.entryId)
        return AnimeHistoryWithRelations(
            id = item.id,
            episodeId = item.itemId,
            animeId = item.entryId,
            title = item.entryTitle,
            episodeNumber = db.getEpisodes(item.entryId).firstOrNull { it.id == item.itemId }?.episodeNumber ?: -1.0,
            seenAt = Date(item.lastReadAt),
            coverData = AnimeCover(
                animeId = item.entryId,
                sourceId = item.sourceId,
                isAnimeFavorite = entry?.favorite ?: false,
                url = item.thumbnailUrl,
                lastModified = entry?.lastModifiedAt ?: 0L,
            ),
        )
    }

    override suspend fun resetAnimeHistory(historyId: Long) {
        db.deleteHistoryItem(historyId)
    }

    override suspend fun getHistoryByAnimeId(animeId: Long): List<AnimeHistory> =
        db.getHistory(limit = 1000)
            .filter { it.mediaType == MediaType.ANIME && it.entryId == animeId }
            .map { AnimeHistory(id = it.id, episodeId = it.itemId, seenAt = Date(it.lastReadAt)) }

    override suspend fun getHistoryByAnimeIds(animeIds: List<Long>): Map<Long, List<AnimeHistory>> {
        val idSet = animeIds.toSet()
        return db.getHistory(limit = 5000)
            .filter { it.mediaType == MediaType.ANIME && it.entryId in idSet }
            .groupBy({ it.entryId }) { AnimeHistory(id = it.id, episodeId = it.itemId, seenAt = Date(it.lastReadAt)) }
    }

    override suspend fun resetHistoryByAnimeId(animeId: Long) {
        db.getHistory(limit = 1000)
            .filter { it.mediaType == MediaType.ANIME && it.entryId == animeId }
            .forEach { db.deleteHistoryItem(it.id) }
    }

    override suspend fun deleteAllAnimeHistory(): Boolean {
        db.getHistory(limit = 5000)
            .filter { it.mediaType == MediaType.ANIME }
            .forEach { db.deleteHistoryItem(it.id) }
        return true
    }

    override suspend fun upsertAnimeHistory(historyUpdate: AnimeHistoryUpdate) {
        db.upsertHistory(
            mediaType = MediaType.ANIME,
            entryId = historyUpdate.episodeId,
            itemId = historyUpdate.episodeId,
            lastReadAt = historyUpdate.seenAt.time,
        )
    }
}
