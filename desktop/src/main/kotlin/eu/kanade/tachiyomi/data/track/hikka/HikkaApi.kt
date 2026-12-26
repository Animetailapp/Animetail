package eu.kanade.tachiyomi.data.track.hikka

import okhttp3.OkHttpClient
import okhttp3.Request

class HikkaApi(
    private val client: OkHttpClient,
) {
    fun fetchJson(path: String): String? {
        val url = if (path.startsWith("http")) path else "$BASE_API_URL/$path"
        val request = Request.Builder().url(url).get().build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body.string()
        }
    }

    companion object {
        const val BASE_URL = "https://hikka.io"
        const val BASE_API_URL = "https://api.hikka.io"
    }
}
