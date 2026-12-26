package tachiyomi.data.history.manga

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.data.Database
import tachiyomi.data.subscribeToList
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryEntry
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import java.util.Date

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class MangaHistoryRepositoryImpl(
    private val database: Database,
) : MangaHistoryRepository {

    override fun getMangaHistory(query: String): Flow<List<MangaHistoryWithRelations>> {
        return database.historyViewQueries
            .history(query, MangaHistoryMapper::mapMangaHistoryWithRelations)
            .subscribeToList()
    }

    override fun getMangaHistoryEntries(query: String): Flow<List<MangaHistoryEntry>> {
        return database.historyViewQueries
            .getHistoryEntries(query, MangaHistoryMapper::mapMangaHistoryEntry)
            .subscribeToList()
    }

    override suspend fun getLastMangaHistory(): MangaHistoryWithRelations? {
        return database.historyViewQueries
            .getLatestHistory(MangaHistoryMapper::mapMangaHistoryWithRelations)
            .awaitAsOneOrNull()
    }

    override suspend fun getTotalReadDuration(): Long {
        return database.historyQueries
            .getReadDuration()
            .awaitAsOne()
    }

    override suspend fun getHistoryByMangaId(mangaId: Long): List<MangaHistory> {
        return database.historyQueries
            .getHistoryByMangaId(mangaId, MangaHistoryMapper::mapMangaHistory)
            .awaitAsList()
    }

    override suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<MangaHistory>> {
        return database.historyQueries
            .getHistoryByMangaIds(mangaIds) { mangaId, id, chapterId, readAt, readDuration ->
                mangaId to MangaHistoryMapper.mapMangaHistory(id, chapterId, readAt, readDuration)
            }
            .awaitAsList()
            .groupBy({ it.first }, { it.second })
    }

    override suspend fun getReadCountsSince(since: Date): Map<Long, Long> {
        return database.historyQueries
            .getReadCountsSince(since) { mangaId, readCount -> mangaId to readCount }
            .awaitAsList()
            .toMap()
    }

    override suspend fun resetMangaHistory(historyIds: Collection<Long>) {
        try {
            database.transaction {
                historyIds.forEach { database.historyQueries.resetHistoryById(it) }
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun deleteAllMangaHistory(): Boolean {
        return try {
            database.historyQueries.removeAllHistory()
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
            false
        }
    }

    override suspend fun deleteResetHistory() {
        database.historyQueries.removeResettedHistory()
    }

    override suspend fun upsertMangaHistory(historyUpdate: MangaHistoryUpdate) {
        try {
            database.historyQueries.upsert(
                chapterId = historyUpdate.chapterId,
                readAt = historyUpdate.readAt,
                readDuration = historyUpdate.sessionReadDuration,
            )
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }
}
