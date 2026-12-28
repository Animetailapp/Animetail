package eu.kanade.tachiyomi.data.track.suwayomi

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

import eu.kanade.tachiyomi.data.track.BaseTracker

class SuwayomiTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.SUWAYOMI,
    name = "Suwayomi",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: SuwayomiApi by lazy {
        SuwayomiApi(
            client = client,
            baseUrlProvider = { this.settingsStore.current.suwayomiUrl },
        )
    }

    override val supportsAnime: Boolean = false
    override val supportsManga: Boolean = true

    fun parseMangaId(raw: String): Long? = raw.toSuwayomiMangaId()
    fun mangaUrl(mangaId: Long): String = buildSuwayomiMangaUrl(settingsStore.current.suwayomiUrl, mangaId)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.suwayomiUrl.isNotBlank()
    override fun username(): String = settingsStore.current.suwayomiUsername.ifBlank {
        if (isLoggedIn) "Suwayomi" else ""
    }

    override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(
        1L to LocaleManager.trOrDefault("reading", "Reading"),
        2L to LocaleManager.trOrDefault("completed", "Completed"),
        5L to LocaleManager.trOrDefault("desktop_track_unread", "Unread"),
    )

    private fun Request.Builder.applySuwayomiAuth(): Request.Builder = apply {
        val user = settingsStore.current.suwayomiUsername.trim()
        val pass = settingsStore.current.suwayomiPassword
        if (user.isNotBlank()) {
            header("Authorization", Credentials.basic(user, pass))
        }
        header("Accept", "application/json")
    }

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val baseUrl = settingsStore.current.suwayomiUrl.trim().trimEnd('/')
        if (mediaType != MediaType.MANGA || baseUrl.isBlank()) return@withContext emptyList()
        val gql = """
            query (${'$'}title: String!) {
              mangas(
                condition: { inLibrary: true }
                filter: { title: { includesInsensitive: ${'$'}title } }
                first: 20
              ) {
                nodes {
                  id
                  title
                  thumbnailUrl
                  chapters { totalCount }
                }
              }
            }
        """.trimIndent()
        val payload = JSONObject()
            .put("query", gql)
            .put("variables", JSONObject().put("title", query.trim()))
            .toString()
        val req = Request.Builder()
            .url("$baseUrl/api/graphql")
            .applySuwayomiAuth()
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val nodes = JSONObject(resp.body.string())
                    .optJSONObject("data")
                    ?.optJSONObject("mangas")
                    ?.optJSONArray("nodes")
                    ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until nodes.length()) {
                        val n = nodes.optJSONObject(i) ?: continue
                        val remoteId = n.optLong("id", 0L)
                        if (remoteId <= 0L) continue
                        val thumb = n.optString("thumbnailUrl").takeIf { it.isNotBlank() }?.let {
                            if (it.startsWith("http")) it else "$baseUrl$it"
                        }
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = n.optString("title"),
                                coverUrl = thumb,
                                totalCount = n.optJSONObject("chapters")?.optLong("totalCount", 0L) ?: 0L,
                                siteUrl = "$baseUrl/manga/$remoteId",
                                mediaType = MediaType.MANGA,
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
        val baseUrl = settingsStore.current.suwayomiUrl.trim().trimEnd('/')
        if (mediaType != MediaType.MANGA || baseUrl.isBlank()) return@withContext false
        val chaptersQuery = """
            query (${'$'}mangaId: Int!, ${'$'}chapterNum: Float!) {
              chapters(
                condition: { mangaId: ${'$'}mangaId, isRead: false }
                filter: { chapterNumber: { lessThanOrEqualTo: ${'$'}chapterNum } }
              ) {
                nodes { id }
              }
            }
        """.trimIndent()
        val queryPayload = JSONObject()
            .put("query", chaptersQuery)
            .put(
                "variables",
                JSONObject()
                    .put("mangaId", remoteId.toInt())
                    .put("chapterNum", progress.toDouble()),
            )
            .toString()
        val queryReq = Request.Builder()
            .url("$baseUrl/api/graphql")
            .applySuwayomiAuth()
            .post(queryPayload.toRequestBody(jsonMime))
            .build()
        val chapterIds = runCatching {
            client.newCall(queryReq).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val nodes = JSONObject(resp.body.string())
                    .optJSONObject("data")
                    ?.optJSONObject("chapters")
                    ?.optJSONArray("nodes")
                    ?: return@withContext true
                buildList {
                    for (i in 0 until nodes.length()) {
                        val cid = nodes.optJSONObject(i)?.optInt("id", 0) ?: 0
                        if (cid > 0) add(cid)
                    }
                }
            }
        }.getOrNull() ?: return@withContext false
        if (chapterIds.isEmpty()) return@withContext true

        val mutation = """
            mutation (${'$'}ids: [Int!]!) {
              updateChapters(input: { ids: ${'$'}ids, patch: { isRead: true } }) {
                chapters { id }
              }
            }
        """.trimIndent()
        val idsArr = JSONArray().apply { chapterIds.forEach { put(it) } }
        val mutPayload = JSONObject()
            .put("query", mutation)
            .put("variables", JSONObject().put("ids", idsArr))
            .toString()
        val mutReq = Request.Builder()
            .url("$baseUrl/api/graphql")
            .applySuwayomiAuth()
            .post(mutPayload.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(mutReq).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

