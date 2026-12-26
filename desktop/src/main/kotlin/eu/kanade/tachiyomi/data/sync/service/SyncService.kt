package eu.kanade.tachiyomi.data.sync.service

interface SyncService {
    val name: String

    suspend fun sync(): Result<String>
}
