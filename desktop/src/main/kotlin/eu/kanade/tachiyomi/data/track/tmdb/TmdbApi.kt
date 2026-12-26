package eu.kanade.tachiyomi.data.track.tmdb

import okhttp3.OkHttpClient
import okhttp3.Request

class TmdbApi(
    private val client: OkHttpClient,
    private val apiKeyProvider: () -> String,
) {
    fun fetchJson(path: String): String? {
        val key = apiKeyProvider().trim()
        if (key.isBlank()) return null
        val sep = if (path.contains("?")) "&" else "?"
        val url = "$BASE_URL/$path${sep}api_key=$key"
        val request = Request.Builder().url(url).get().build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body.string()
        }
    }

    companion object {
        const val BASE_URL = "https://api.themoviedb.org/3"
        const val IMAGE_BASE_URL = "https://image.tmdb.org/t/p"
    }
}
