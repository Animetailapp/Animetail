package eu.kanade.tachiyomi.data.sync.service

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.i18n.LocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class SyncYomiSyncService(
    private val client: OkHttpClient,
    private val hostProvider: () -> String,
    private val apiKeyProvider: () -> String,
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val tempDir: File,
    private val settingsStore: SettingsStore? = null,
) : SyncService {
    override val name: String = "SyncYomi"

    override suspend fun sync(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val host = hostProvider().trim().trimEnd('/')
            val apiKey = apiKeyProvider().trim()
            require(host.isNotBlank()) {
                LocaleManager.trOrDefault("desktop_err_syncyomi_host_empty", "SyncYomi server URL is empty.")
            }
            require(apiKey.isNotBlank()) {
                LocaleManager.trOrDefault("desktop_err_syncyomi_key_empty", "SyncYomi API key is empty.")
            }
            tempDir.mkdirs()
            val endpoint = "$host/api/sync/content"
            val getReq = Request.Builder()
                .url(endpoint)
                .header("X-API-Token", apiKey)
                .get()
                .build()
            var pulled = false
            val pullFile = File(tempDir, "syncyomi_pull_${System.nanoTime()}.tachibk")
            val pushFile = File(tempDir, "syncyomi_push_${System.nanoTime()}.tachibk")
            try {
                client.newCall(getReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val bytes = resp.body.bytes()
                        if (bytes.isNotEmpty()) {
                            pullFile.writeBytes(bytes)
                            BackupManager.importBackup(pullFile, sqlDelight, extrasStore, settingsStore = settingsStore)
                            pulled = true
                        }
                    }
                }
                BackupManager.exportBackup(pushFile, sqlDelight, extrasStore, settingsStore = settingsStore)
                val body = pushFile.readBytes().toRequestBody("application/octet-stream".toMediaType())
                val putReq = Request.Builder()
                    .url(endpoint)
                    .header("X-API-Token", apiKey)
                    .put(body)
                    .build()
                client.newCall(putReq).execute().use { resp ->
                    check(resp.isSuccessful) { "HTTP ${resp.code}" }
                }
                if (pulled) "SyncYomi synced (merged and uploaded)." else "SyncYomi uploaded."
            } finally {
                runCatching { pullFile.delete() }
                runCatching { pushFile.delete() }
            }
        }
    }
}
