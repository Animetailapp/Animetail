package tachiyomi.data.history.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import java.util.Date

class MangaHistoryRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val legacyDb: DesktopDatabase? = null,
) : MangaHistoryRepository {

    constructor(db: DesktopDatabase) : this(db.sqlDelight, db.extrasStore, db)

    private fun resolveMangaId(id: Long): Long =
        legacyDb?.resolveSqlDelightEntryId(id, MediaType.MANGA) ?: id

    override fun getMangaHistory(query: String): Flow<List<MangaHistoryWithRelations>> =
        sqlDelight.changes.map {
            val q = query.trim()
            val historyItems = sqlDelight.getHistory(MediaType.MANGA, limit = 500, extrasStore = extrasStore)
                .filter { q.isEmpty() || it.entryTitle.contains(q, ignoreCase = true) || it.itemName.contains(q, ignoreCase = true) }
            val mangasById = sqlDelight.getAllMangaRows().associateBy { it.id }
            val chsByManga = sqlDelight.getChaptersByMangaIds(historyItems.map { it.entryId }.distinct())
            val durationsByChapter = sqlDelight.getMangaHistoryByMangaIds(historyItems.map { it.entryId }.distinct())
                .associateBy({ it.chapter_id }) { it.read_duration }
            historyItems.map { item ->
                val manga = mangasById[item.entryId]
                val ch = chsByManga[item.entryId]?.firstOrNull { it.id == item.itemId }
                MangaHistoryMapper.mapMangaHistoryWithRelations(
                    historyId = item.id,
                    mangaId = item.entryId,
                    chapterId = item.itemId,
                    title = item.entryTitle,
                    thumbnailUrl = item.thumbnailUrl,
                    sourceId = item.sourceId,
                    isFavorite = manga?.user_favorite_at != null,
                    coverLastModified = manga?.state_cover_last_modified ?: 0L,
                    chapterNumber = ch?.remote_chapter_number ?: -1.0,
                    lastPageRead = ch?.user_last_page_read ?: 0L,
                    readAt = Date(item.lastReadAt),
                    readDuration = durationsByChapter[item.itemId] ?: 0L,
                )
            }
        }

    override suspend fun getLastMangaHistory(): MangaHistoryWithRelations? {
        val item = sqlDelight.getHistory(MediaType.MANGA, limit = 1, extrasStore = extrasStore).firstOrNull()
            ?: return null
        val manga = sqlDelight.getMangaById(item.entryId)
        val ch = sqlDelight.getChapterById(item.itemId)
        val duration = sqlDelight.getMangaHistoryByMangaId(item.entryId)
            .firstOrNull { it.chapter_id == item.itemId }?.read_duration ?: 0L
        return MangaHistoryMapper.mapMangaHistoryWithRelations(
            historyId = item.id,
            mangaId = item.entryId,
            chapterId = item.itemId,
            title = item.entryTitle,
            thumbnailUrl = item.thumbnailUrl,
            sourceId = item.sourceId,
            isFavorite = manga?.user_favorite_at != null,
            coverLastModified = manga?.state_cover_last_modified ?: 0L,
            chapterNumber = ch?.remote_chapter_number ?: -1.0,
            lastPageRead = ch?.user_last_page_read ?: 0L,
            readAt = Date(item.lastReadAt),
            readDuration = duration,
        )
    }

    override suspend fun getTotalReadDuration(): Long = sqlDelight.getTotalReadDuration()

    override suspend fun getHistoryByMangaId(mangaId: Long): List<MangaHistory> =
        sqlDelight.getMangaHistoryByMangaId(resolveMangaId(mangaId))
            .map {
                MangaHistoryMapper.mapMangaHistory(
                    id = it.id,
                    chapterId = it.chapter_id,
                    readAt = it.read_at,
                    readDuration = it.read_duration,
                )
            }

    override suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<MangaHistory>> {
        val resolvedByOrig = mangaIds.associateWith { resolveMangaId(it) }
        val grouped = sqlDelight.getMangaHistoryByMangaIds(resolvedByOrig.values.distinct())
            .groupBy({ it.manga_id }) {
                MangaHistoryMapper.mapMangaHistory(
                    id = it.id,
                    chapterId = it.chapter_id,
                    readAt = it.read_at,
                    readDuration = it.read_duration,
                )
            }
        return mangaIds.associateWith { id -> grouped[resolvedByOrig[id]].orEmpty() }
    }

    override suspend fun resetMangaHistory(historyId: Long) {
        sqlDelight.resetHistoryById(MediaType.MANGA, historyId)
    }

    override suspend fun resetHistoryByMangaId(mangaId: Long) {
        sqlDelight.resetHistoryByEntryId(MediaType.MANGA, resolveMangaId(mangaId))
    }

    override suspend fun deleteAllMangaHistory(): Boolean {
        sqlDelight.deleteAllHistory(MediaType.MANGA)
        return true
    }

    override suspend fun deleteResetHistory() {
        sqlDelight.deleteResetHistory(MediaType.MANGA)
    }

    override suspend fun upsertMangaHistory(historyUpdate: MangaHistoryUpdate) {
        sqlDelight.upsertMangaHistoryByChapterId(
            chapterId = historyUpdate.chapterId,
            readAt = historyUpdate.readAt.time,
            readDuration = historyUpdate.sessionReadDuration,
        )
    }
}
