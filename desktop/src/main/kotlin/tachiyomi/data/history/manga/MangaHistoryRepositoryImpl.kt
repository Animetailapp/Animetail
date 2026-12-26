package tachiyomi.data.history.manga

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.entries.manga.model.MangaCover
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import java.util.Date

class MangaHistoryRepositoryImpl(
    private val db: DesktopDatabase,
) : MangaHistoryRepository {

    override fun getMangaHistory(query: String): Flow<List<MangaHistoryWithRelations>> =
        db.changes.map {
            val q = query.trim()
            db.getHistory(limit = 500)
                .filter { it.mediaType == MediaType.MANGA }
                .filter { q.isEmpty() || it.entryTitle.contains(q, ignoreCase = true) || it.itemName.contains(q, ignoreCase = true) }
                .map { item ->
                    val entry = db.getEntryById(item.entryId)
                    val ch = db.getChapters(item.entryId).firstOrNull { it.id == item.itemId }
                    MangaHistoryWithRelations(
                        id = item.id,
                        chapterId = item.itemId,
                        mangaId = item.entryId,
                        title = item.entryTitle,
                        chapterNumber = ch?.chapterNumber ?: -1.0,
                        lastPageRead = ch?.lastPageRead ?: 0L,
                        readAt = Date(item.lastReadAt),
                        readDuration = 0L,
                        coverData = MangaCover(
                            mangaId = item.entryId,
                            sourceId = item.sourceId,
                            isMangaFavorite = entry?.favorite ?: false,
                            url = item.thumbnailUrl,
                            lastModified = entry?.lastModifiedAt ?: 0L,
                        ),
                    )
                }
        }

    override suspend fun getLastMangaHistory(): MangaHistoryWithRelations? {
        val item = db.getHistory(limit = 50).firstOrNull { it.mediaType == MediaType.MANGA } ?: return null
        val entry = db.getEntryById(item.entryId)
        val ch = db.getChapters(item.entryId).firstOrNull { it.id == item.itemId }
        return MangaHistoryWithRelations(
            id = item.id,
            chapterId = item.itemId,
            mangaId = item.entryId,
            title = item.entryTitle,
            chapterNumber = ch?.chapterNumber ?: -1.0,
            lastPageRead = ch?.lastPageRead ?: 0L,
            readAt = Date(item.lastReadAt),
            readDuration = 0L,
            coverData = MangaCover(
                mangaId = item.entryId,
                sourceId = item.sourceId,
                isMangaFavorite = entry?.favorite ?: false,
                url = item.thumbnailUrl,
                lastModified = entry?.lastModifiedAt ?: 0L,
            ),
        )
    }

    override suspend fun getTotalReadDuration(): Long = 0L

    override suspend fun getHistoryByMangaId(mangaId: Long): List<MangaHistory> =
        db.getHistory(limit = 1000)
            .filter { it.mediaType == MediaType.MANGA && it.entryId == mangaId }
            .map { MangaHistory(id = it.id, chapterId = it.itemId, readAt = Date(it.lastReadAt), readDuration = 0L) }

    override suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<MangaHistory>> {
        val idSet = mangaIds.toSet()
        return db.getHistory(limit = 5000)
            .filter { it.mediaType == MediaType.MANGA && it.entryId in idSet }
            .groupBy({ it.entryId }) { MangaHistory(id = it.id, chapterId = it.itemId, readAt = Date(it.lastReadAt), readDuration = 0L) }
    }

    override suspend fun resetMangaHistory(historyId: Long) {
        db.deleteHistoryItem(historyId)
    }

    override suspend fun resetHistoryByMangaId(mangaId: Long) {
        db.getHistory(limit = 1000)
            .filter { it.mediaType == MediaType.MANGA && it.entryId == mangaId }
            .forEach { db.deleteHistoryItem(it.id) }
    }

    override suspend fun deleteAllMangaHistory(): Boolean {
        db.getHistory(limit = 5000)
            .filter { it.mediaType == MediaType.MANGA }
            .forEach { db.deleteHistoryItem(it.id) }
        return true
    }

    override suspend fun deleteResetHistory() {
        // Desktop history rows are removed directly on reset.
    }

    override suspend fun upsertMangaHistory(historyUpdate: MangaHistoryUpdate) {
        db.upsertHistory(
            mediaType = MediaType.MANGA,
            entryId = historyUpdate.chapterId,
            itemId = historyUpdate.chapterId,
            lastReadAt = historyUpdate.readAt.time,
        )
    }
}
