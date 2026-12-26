package eu.kanade.tachiyomi.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class AiringScheduleEntry(
    val mediaId: Int,
    val title: String,
    val episode: Int,
    val airingAtSeconds: Long,
)

class AniChartApi(
    private val client: OkHttpClient,
) {
    suspend fun fetchUpcomingAiring(
        fromEpochSeconds: Long,
        toEpochSeconds: Long,
        page: Int = 1,
        perPage: Int = 25,
    ): List<AiringScheduleEntry> = withContext(Dispatchers.IO) {
        val query = """
            query (${'$'}page: Int, ${'$'}perPage: Int, ${'$'}from: Int, ${'$'}to: Int) {
              Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                airingSchedules(airingAt_greater: ${'$'}from, airingAt_lesser: ${'$'}to, sort: TIME) {
                  episode
                  airingAt
                  media {
                    id
                    title { romaji userPreferred }
                  }
                }
              }
            }
        """.trimIndent()
        val payload = JSONObject()
            .put("query", query)
            .put(
                "variables",
                JSONObject()
                    .put("page", page)
                    .put("perPage", perPage)
                    .put("from", fromEpochSeconds.toInt())
                    .put("to", toEpochSeconds.toInt()),
            )
            .toString()
        val req = Request.Builder()
            .url("https://graphql.anilist.co")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext emptyList()
            val root = runCatching { JSONObject(resp.body.string()) }.getOrNull() ?: return@withContext emptyList()
            val schedules = root.optJSONObject("data")
                ?.optJSONObject("Page")
                ?.optJSONArray("airingSchedules")
                ?: return@withContext emptyList()
            buildList {
                for (i in 0 until schedules.length()) {
                    val obj = schedules.optJSONObject(i) ?: continue
                    val media = obj.optJSONObject("media") ?: continue
                    val titleObj = media.optJSONObject("title")
                    val title = titleObj?.optString("userPreferred").orEmpty()
                        .ifBlank { titleObj?.optString("romaji").orEmpty() }
                    add(
                        AiringScheduleEntry(
                            mediaId = media.optInt("id"),
                            title = title,
                            episode = obj.optInt("episode"),
                            airingAtSeconds = obj.optLong("airingAt"),
                        ),
                    )
                }
            }
        }
    }
}
