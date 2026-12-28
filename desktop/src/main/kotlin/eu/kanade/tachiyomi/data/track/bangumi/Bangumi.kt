package eu.kanade.tachiyomi.data.track.bangumi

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

class BangumiTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.BANGUMI,
    name = "Bangumi",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: BangumiApi by lazy {
        BangumiApi(
            buildAuthenticatedClient(
                BangumiInterceptor(
                    tokenProvider = { this.settingsStore.current.bangumiToken },
                    userAgent = UnifiedTrackerManager.DESKTOP_USER_AGENT,
                ),
            ),
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = true

    fun statusToCollectionType(status: Long): Int = BangumiUtils.localToCollectionType(status)
    fun collectionTypeToLocal(type: Int?): Long = BangumiUtils.collectionTypeToLocal(type)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.bangumiToken.isNotBlank()
    override fun username(): String = settingsStore.current.bangumiUsername
    override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> {
        val doing = if (mediaType == MediaType.ANIME) {
            LocaleManager.trOrDefault("watching", "Watching")
        } else {
            LocaleManager.trOrDefault("reading", "Reading")
        }
        return listOf(
            3L to doing,
            2L to LocaleManager.trOrDefault("completed", "Completed"),
            4L to LocaleManager.trOrDefault("on_hold", "On hold"),
            5L to LocaleManager.trOrDefault("dropped", "Dropped"),
            1L to LocaleManager.trOrDefault(
                if (mediaType == MediaType.ANIME) "plan_to_watch" else "plan_to_read",
                "Plan",
            ),
        )
    }

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val typeFilter = if (mediaType == MediaType.ANIME) 2 else 1
        val payload = JSONObject()
            .put("keyword", query.trim())
            .put("sort", "match")
            .put("filter", JSONObject().put("type", JSONArray().put(typeFilter)))
            .toString()
        val reqBuilder = Request.Builder()
            .url("https://api.bgm.tv/v0/search/subjects?limit=15")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
        settingsStore.current.bangumiToken.takeIf { it.isNotBlank() }?.let {
            reqBuilder.header("Authorization", "Bearer $it")
        }
        runCatching {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val data = JSONObject(resp.body.string()).optJSONArray("data") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val remoteId = obj.optLong("id", 0L)
                        if (remoteId <= 0L) continue
                        val title = obj.optString("name_cn").ifBlank { obj.optString("name") }
                        val cover = obj.optJSONObject("images")?.optString("large")
                            ?.ifBlank { obj.optJSONObject("images")?.optString("common") }
                            ?.takeIf { it.isNotBlank() }
                        val total = if (mediaType == MediaType.ANIME) {
                            obj.optLong("eps", 0L)
                        } else {
                            obj.optLong("volumes", 0L)
                        }
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = title,
                                coverUrl = cover,
                                totalCount = total,
                                siteUrl = "https://bgm.tv/subject/$remoteId",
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
        val token = settingsStore.current.bangumiToken
        if (token.isBlank()) return@withContext false
        val bgmType = status.toInt().coerceIn(1, 5)
        val payload = JSONObject()
            .put("type", bgmType)
            .put("ep_status", progress.coerceAtLeast(0))
            .put("rate", score.toInt().coerceIn(0, 10))
            .toString()
        val req = Request.Builder()
            .url("https://api.bgm.tv/v0/users/-/collections/$remoteId")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

