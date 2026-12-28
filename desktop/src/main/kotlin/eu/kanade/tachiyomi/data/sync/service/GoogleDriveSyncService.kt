package eu.kanade.tachiyomi.data.sync.service

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.DesktopDatabase
import okhttp3.OkHttpClient
import java.io.File
import com.animetail.desktop.network.GoogleDriveSyncService as DesktopGoogleDriveSyncService

class GoogleDriveSyncService(
    client: OkHttpClient,
    private val tokenProvider: () -> String,
    private val db: DesktopDatabase,
    private val tempDir: File,
    private val settingsStore: SettingsStore? = null,
) : SyncService {
    private val delegate = DesktopGoogleDriveSyncService(client)

    override val name: String = "Google Drive"

    override suspend fun sync(): Result<String> = delegate.syncNow(
        token = tokenProvider(),
        db = db,
        tempDir = tempDir,
        settingsStore = settingsStore,
    )

    suspend fun purge(): Result<Boolean> = delegate.purgeSyncData(tokenProvider())

    suspend fun fetchAccountEmail(token: String = tokenProvider()): Result<String> =
        delegate.fetchAccountEmail(token)
}
