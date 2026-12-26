package eu.kanade.tachiyomi.data.track.anilist

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class AnilistApi(
    private val client: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun buildGraphQlRequest(query: String, variablesJson: String = "{}"): Request {
        val payload = """{"query":${escapeJsonString(query)},"variables":$variablesJson}"""
        return Request.Builder()
            .url(API_URL)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()
    }

    fun executeQuery(query: String, variablesJson: String = "{}"): String? {
        val request = buildGraphQlRequest(query, variablesJson)
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body.string()
        }
    }

    companion object {
        const val API_URL = "https://graphql.anilist.co/"
        const val SITE_URL = "https://anilist.co"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun escapeJsonString(value: String): String = buildString {
            append('"')
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
            append('"')
        }
    }
}
