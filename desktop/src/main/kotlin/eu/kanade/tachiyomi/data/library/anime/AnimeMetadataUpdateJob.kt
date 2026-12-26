package eu.kanade.tachiyomi.data.library.anime

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AnimeMetadataUpdateJob(
    private val notifier: AnimeLibraryUpdateNotifier = AnimeLibraryUpdateNotifier(),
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
