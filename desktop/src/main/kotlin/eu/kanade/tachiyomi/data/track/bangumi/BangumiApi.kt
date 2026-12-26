package eu.kanade.tachiyomi.data.track.bangumi

import okhttp3.OkHttpClient
import okhttp3.Request

class BangumiApi(
    private val client: OkHttpClient,
) {
    fun buildSubjectUrl(subjectId: Long): String = "$API_URL/v0/subjects/$subjectId"

    fun fetchJson(url: String): String? {
        val request = Request.Builder().url(url).get().build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body.string()
        }
    }

    companion object {
        const val API_URL = "https://api.bgm.tv"
        const val BASE_URL = "https://bgm.tv"
    }
}
