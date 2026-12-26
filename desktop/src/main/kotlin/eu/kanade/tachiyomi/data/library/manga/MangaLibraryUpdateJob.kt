package eu.kanade.tachiyomi.data.library.manga

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MangaLibraryUpdateJob(
    private val notifier: MangaLibraryUpdateNotifier = MangaLibraryUpdateNotifier(),
) {
    suspend fun run(
        categoryId: Long? = null,
        updateAction: suspend (Long?) -> List<Pair<String, Int>>,
    ): Result<List<Pair<String, Int>>> = withContext(Dispatchers.IO) {
        runCatching {
            val updates = updateAction(categoryId)
            if (updates.isNotEmpty()) {
                notifier.showUpdateNotifications(updates)
            }
            updates
        }.onFailure {
            notifier.showUpdateErrorNotification(1)
        }
    }
}
