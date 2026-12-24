package tachiyomi.domain.history.anime.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository

@Inject
class RemoveAnimeHistory(
    private val repository: AnimeHistoryRepository,
) {

    suspend fun awaitAll(): Boolean {
        return repository.deleteAllAnimeHistory()
    }

    suspend fun awaitEntries(historyIds: Collection<Long>) {
        repository.resetAnimeHistory(historyIds)
    }
}
