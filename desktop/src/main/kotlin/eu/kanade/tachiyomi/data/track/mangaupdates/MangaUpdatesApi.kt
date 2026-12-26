package eu.kanade.tachiyomi.data.track.mangaupdates

import okhttp3.OkHttpClient
import okhttp3.Request

class MangaUpdatesApi(
    private val client: OkHttpClient,
) {
    fun fetchJson(path: String): String? {
        val url = if (path.startsWith("http")) path else "$BASE_URL/$path"
        val request = Request.Builder().url(url).get().build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body.string()
        }
    }

    companion object {
        const val BASE_URL = "https://api.mangaupdates.com/v1"
        const val READING_LIST = 0L
    }
}
