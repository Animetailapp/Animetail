package eu.kanade.tachiyomi.data.track.jellyfin

import okhttp3.OkHttpClient
import okhttp3.Request

class JellyfinApi(
    private val client: OkHttpClient,
    private val baseUrlProvider: () -> String,
) {
    fun fetchJson(path: String): String? {
        val base = baseUrlProvider().trimEnd('/')
        if (base.isBlank()) return null
        val request = Request.Builder().url("$base/$path").get().build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body.string()
        }
    }
}
