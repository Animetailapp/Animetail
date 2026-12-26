package tachiyomi.domain.history.manga.repository

import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryEntry
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import java.util.Date

interface MangaHistoryRepository {

    fun getMangaHistory(query: String): Flow<List<MangaHistoryWithRelations>>

    fun getMangaHistoryEntries(query: String): Flow<List<MangaHistoryEntry>>

    suspend fun getLastMangaHistory(): MangaHistoryWithRelations?

    suspend fun getTotalReadDuration(): Long

    suspend fun getHistoryByMangaId(mangaId: Long): List<MangaHistory>

    suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<MangaHistory>>

    /** How many chapters of each manga were read since [since], the most read first. */
    suspend fun getReadCountsSince(since: Date): Map<Long, Long>

    suspend fun resetMangaHistory(historyIds: Collection<Long>)

    suspend fun deleteAllMangaHistory(): Boolean

    suspend fun deleteResetHistory()

    suspend fun upsertMangaHistory(historyUpdate: MangaHistoryUpdate)
}
