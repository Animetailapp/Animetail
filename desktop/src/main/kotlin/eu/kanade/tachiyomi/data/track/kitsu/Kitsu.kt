package eu.kanade.tachiyomi.data.track.kitsu

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Base64
import kotlin.math.floor

import com.animetail.desktop.track.AniListService
import com.animetail.desktop.track.DesktopTracker
import com.animetail.desktop.track.MyAnimeListService
import com.animetail.desktop.track.TmdbService
import com.animetail.desktop.track.TrackerSearchResult
import com.animetail.desktop.track.UnifiedTrackerManager

class KitsuTracker(
    private val client: OkHttpClient,
    private val settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : DesktopTracker {
    override val id: Long = TrackerIds.KITSU
    override val name: String = "Kitsu"
    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = true

    override fun isLoggedIn(): Boolean = settingsStore.current.kitsuToken.isNotBlank()
    override fun username(): String = settingsStore.current.kitsuUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val field = if (mediaType == MediaType.ANIME) "searchAnimeByTitle" else "searchMangaByTitle"
        val countField = if (mediaType == MediaType.ANIME) "episodeCount" else "chapterCount"
        val typePath = if (mediaType == MediaType.ANIME) "anime" else "manga"
        val gql = """
            query (${'$'}title: String!) {
              $field(title: ${'$'}title, first: 15) {
                nodes {
                  id
                  slug
                  titles { canonical }
                  posterImage { original { url } }
                  $countField
                }
              }
            }
        """.trimIndent()
        val payload = JSONObject()
            .put("query", gql)
            .put("variables", JSONObject().put("title", query))
            .toString()
        val req = Request.Builder()
            .url("https://kitsu.app/api/graphql")
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val nodes = JSONObject(resp.body.string())
                    .optJSONObject("data")
                    ?.optJSONObject(field)
                    ?.optJSONArray("nodes")
                    ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until nodes.length()) {
                        val n = nodes.optJSONObject(i) ?: continue
                        val remoteId = n.optString("id").toLongOrNull() ?: continue
                        val slug = n.optString("slug").ifBlank { remoteId.toString() }
                        val title = n.optJSONObject("titles")?.optString("canonical").orEmpty()
                        val cover = n.optJSONObject("posterImage")
                            ?.optJSONObject("original")
                            ?.optString("url")
                            ?.takeIf { it.isNotBlank() }
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = title,
                                coverUrl = cover,
                                totalCount = n.optLong(countField, 0L),
                                siteUrl = "https://kitsu.app/$typePath/$slug",
                                mediaType = mediaType,
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun syncProgress(
        mediaType: MediaType,
        remoteId: Long,
        progress: Int,
        status: Long,
        score: Double,
    ): Boolean = withContext(Dispatchers.IO) {
        val token = settingsStore.current.kitsuToken
        if (token.isBlank()) return@withContext false
        val kitsuType = if (mediaType == MediaType.ANIME) "ANIME" else "MANGA"
        val kitsuStatus = when (status) {
            2L -> "COMPLETED"
            3L -> "ON_HOLD"
            4L -> "DROPPED"
            5L -> "PLANNED"
            else -> "CURRENT"
        }
        val gql = """
            mutation (${'$'}input: LibraryEntryCreateInput!) {
              libraryEntry {
                create(input: ${'$'}input) {
                  libraryEntry { id progress }
                }
              }
            }
        """.trimIndent()
        val input = JSONObject()
            .put("mediaId", remoteId.toString())
            .put("mediaType", kitsuType)
            .put("status", kitsuStatus)
            .put("progress", progress.coerceAtLeast(0))
        if (score > 0.0) {
            input.put("rating", (score * 2.0).toInt().coerceIn(2, 20))
        }
        val payload = JSONObject()
            .put("query", gql)
            .put("variables", JSONObject().put("input", input))
            .toString()
        val req = Request.Builder()
            .url("https://kitsu.app/api/graphql")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

