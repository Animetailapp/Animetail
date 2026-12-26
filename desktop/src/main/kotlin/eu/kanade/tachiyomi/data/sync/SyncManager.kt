package eu.kanade.tachiyomi.data.sync

import eu.kanade.tachiyomi.data.sync.service.SyncService

class SyncManager(
    private val services: List<SyncService> = emptyList(),
    private val activeIndexProvider: () -> Int = { 0 },
) {
    fun getActiveService(): SyncService? = services.getOrNull(activeIndexProvider())

    suspend fun syncActiveService(): Result<String> {
        val service = getActiveService()
            ?: return Result.failure(IllegalStateException("No sync service configured."))
        return service.sync()
    }
}
