package tachiyomi.domain.history.manga.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryEntry
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository

@Inject
class GetMangaHistory(
    private val repository: MangaHistoryRepository,
) {

    suspend fun await(mangaId: Long): List<MangaHistory> {
        return repository.getHistoryByMangaId(mangaId)
    }

    fun subscribe(query: String): Flow<List<MangaHistoryWithRelations>> {
        return repository.getMangaHistory(query)
    }

    fun subscribeEntries(query: String): Flow<List<MangaHistoryEntry>> {
        return repository.getMangaHistoryEntries(query)
    }
}
