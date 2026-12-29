package com.animetail.desktop.network

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.i18n.LocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder

class GoogleDriveSyncService(
    private val client: OkHttpClient,
) {
    suspend fun syncNow(
        token: String,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore? = null,
        tempDir: File,
        settingsStore: SettingsStore? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val accessToken = token.trim()
            require(accessToken.isNotBlank()) {
                LocaleManager.trOrDefault("desktop_err_gdrive_token_empty", "Google Drive token is empty.")
            }
            tempDir.mkdirs()

            val pullFile = File(tempDir, "gdrive_pull_${System.nanoTime()}.tachibk")
            val pushFile = File(tempDir, "gdrive_push_${System.nanoTime()}.tachibk")

            try {
                val existingFileId = findSyncFileId(accessToken)
                var pulled = false

                if (existingFileId != null) {
                    val remoteBytes = downloadFile(accessToken, existingFileId)
                    if (remoteBytes.isNotEmpty()) {
                        pullFile.writeBytes(remoteBytes)
                        BackupManager.importBackup(pullFile, sqlDelight, extrasStore, settingsStore = settingsStore)
                        pulled = true
                    }
                }

                BackupManager.exportBackup(pushFile, sqlDelight, extrasStore, settingsStore = settingsStore)
                val pushBytes = pushFile.readBytes()

                if (existingFileId != null) {
                    updateFile(accessToken, existingFileId, pushBytes)
                } else {
                    createFile(accessToken, pushBytes)
                }

                if (pulled) {
                    LocaleManager.trOrDefault(
                        "desktop_sync_gdrive_merged",
                        "Google Drive synced (downloaded, merged, and uploaded).",
                    )
                } else {
                    LocaleManager.trOrDefault(
                        "desktop_sync_gdrive_uploaded",
                        "Library uploaded to Google Drive (appDataFolder).",
                    )
                }
            } finally {
                runCatching { pullFile.delete() }
                runCatching { pushFile.delete() }
            }
        }
    }

    suspend fun purgeSyncData(token: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val accessToken = token.trim()
            require(accessToken.isNotBlank()) {
                LocaleManager.trOrDefault("desktop_err_gdrive_token_empty", "Google Drive token is empty.")
            }
            val fileId = findSyncFileId(accessToken) ?: return@runCatching false
            val req = Request.Builder()
                .url("$DRIVE_API_BASE/files/$fileId")
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 404) {
                    throw IOException(
                        LocaleManager.trOrDefault("desktop_err_http", "Google Drive delete HTTP %d", resp.code),
                    )
                }
                true
            }
        }
    }

    suspend fun fetchAccountEmail(token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val accessToken = token.trim()
            require(accessToken.isNotBlank()) {
                LocaleManager.trOrDefault("desktop_err_gdrive_token_empty", "Google Drive token is empty.")
            }
            val req = Request.Builder()
                .url("$DRIVE_API_BASE/about?fields=user(emailAddress,displayName)")
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException(
                        LocaleManager.trOrDefault("desktop_err_http", "Google Drive about HTTP %d", resp.code),
                    )
                }
                val user = JSONObject(resp.body.string()).optJSONObject("user")
                user?.optString("emailAddress")
                    ?.ifBlank { user.optString("displayName") }
                    ?.ifBlank { "Google Drive" }
                    ?: "Google Drive"
            }
        }
    }

    private fun findSyncFileId(accessToken: String): String? {
        val query = URLEncoder.encode("name='$SYNC_FILE_NAME' and trashed=false", Charsets.UTF_8)
        val url = "$DRIVE_API_BASE/files?spaces=appDataFolder&q=$query" +
            "&fields=files(id,name,modifiedTime)&orderBy=modifiedTime+desc"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault("desktop_err_http", "Google Drive list HTTP %d", resp.code),
                )
            }
            val files = JSONObject(resp.body.string()).optJSONArray("files")
            files?.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
        }
    }

    private fun downloadFile(accessToken: String, fileId: String): ByteArray {
        val req = Request.Builder()
            .url("$DRIVE_API_BASE/files/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault("desktop_err_http", "Google Drive download HTTP %d", resp.code),
                )
            }
            resp.body.bytes()
        }
    }

    private fun updateFile(accessToken: String, fileId: String, bytes: ByteArray) {
        val req = Request.Builder()
            .url("$DRIVE_UPLOAD_BASE/files/$fileId?uploadType=media")
            .header("Authorization", "Bearer $accessToken")
            .patch(bytes.toRequestBody(OCTET_STREAM_MEDIA_TYPE))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault("desktop_err_http", "Google Drive update HTTP %d", resp.code),
                )
            }
        }
    }

    private fun createFile(accessToken: String, bytes: ByteArray) {
        val metadata = JSONObject()
            .put("name", SYNC_FILE_NAME)
            .put("parents", JSONArray().put("appDataFolder"))
            .toString()
        val multipart = MultipartBody.Builder()
            .setType(MULTIPART_RELATED)
            .addPart(metadata.toRequestBody(JSON_MEDIA_TYPE))
            .addPart(bytes.toRequestBody(OCTET_STREAM_MEDIA_TYPE))
            .build()
        val req = Request.Builder()
            .url("$DRIVE_UPLOAD_BASE/files?uploadType=multipart")
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .post(multipart)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault("desktop_err_http", "Google Drive upload HTTP %d", resp.code),
                )
            }
        }
    }

    companion object {
        private const val DRIVE_API_BASE = "https://www.googleapis.com/drive/v3"
        private const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3"
        private const val SYNC_FILE_NAME = "animetail_sync.tachibk"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val OCTET_STREAM_MEDIA_TYPE = "application/octet-stream".toMediaType()
        private val MULTIPART_RELATED = "multipart/related".toMediaType()
    }
}
