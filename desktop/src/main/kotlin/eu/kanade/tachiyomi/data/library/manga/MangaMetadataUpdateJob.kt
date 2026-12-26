package eu.kanade.tachiyomi.data.library.manga

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MangaMetadataUpdateJob(
    private val notifier: MangaLibraryUpdateNotifier = MangaLibraryUpdateNotifier(),
) {
    suspend fun run(
        categoryId: Long? = null,
        refreshAction: suspend (Long?) -> Int,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            notifier.showProgressNotification(emptyList(), 0, 0)
            refreshAction(categoryId)
        }.onFailure {
            notifier.showUpdateErrorNotification(1)
        }
    }
}
