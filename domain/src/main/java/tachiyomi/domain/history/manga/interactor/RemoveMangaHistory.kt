package tachiyomi.domain.history.manga.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository

@Inject
class RemoveMangaHistory(
    private val repository: MangaHistoryRepository,
) {

    suspend fun awaitAll(): Boolean {
        return repository.deleteAllMangaHistory()
    }

    suspend fun awaitEntries(historyIds: Collection<Long>) {
        repository.resetMangaHistory(historyIds)
    }
}
