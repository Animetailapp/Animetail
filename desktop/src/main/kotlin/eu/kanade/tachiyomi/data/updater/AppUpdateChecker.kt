package eu.kanade.tachiyomi.data.updater

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

sealed interface AppUpdateResult {
    data class NewUpdate(val version: String, val releaseNotes: String, val releaseUrl: String) : AppUpdateResult
    data object NoNewUpdate : AppUpdateResult
}

class AppUpdateChecker(
    private val client: OkHttpClient,
    private val currentVersion: String,
    private val releasesApiUrl: String = "https://api.github.com/repos/dark-Animetail/Animetail/releases/latest",
) {
    suspend fun checkForUpdate(): AppUpdateResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(releasesApiUrl)
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext AppUpdateResult.NoNewUpdate
            val body = response.body.string()
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@withContext AppUpdateResult.NoNewUpdate
            val tag = json.optString("tag_name").trim().removePrefix("v")
            val notes = json.optString("body")
            val url = json.optString("html_url")
            if (tag.isNotBlank() && isNewerVersion(tag, currentVersion.removePrefix("v"))) {
                AppUpdateResult.NewUpdate(version = tag, releaseNotes = notes, releaseUrl = url)
            } else {
                AppUpdateResult.NoNewUpdate
            }
        }
    }

    internal fun isNewerVersion(candidate: String, current: String): Boolean {
        val cParts = candidate.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val curParts = current.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val len = maxOf(cParts.size, curParts.size)
        for (i in 0 until len) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
