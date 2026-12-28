package eu.kanade.tachiyomi.data.track.hikka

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

class HikkaTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.HIKKA,
    name = "Hikka",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: HikkaApi by lazy {
        HikkaApi(
            buildAuthenticatedClient(
                HikkaInterceptor(tokenProvider = { this.settingsStore.current.hikkaToken }),
            ),
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = true

    fun parseNumericId(value: String): Long = stringToNumber(value)
    fun apiStatusToLocal(status: String?): Long = toTrackStatus(status)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.hikkaToken.isNotBlank()
    override fun username(): String = settingsStore.current.hikkaUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val typePath = if (mediaType == MediaType.ANIME) "anime" else "manga"
        val payload = JSONObject()
            .put("query", query.trim())
            .put("only_translated", false)
            .put("score", JSONArray().put(0).put(10))
            .put("sort", JSONArray().put("score:desc").put("scored_by:desc"))
            .toString()
        val reqBuilder = Request.Builder()
            .url("https://api.hikka.io/$typePath?page=1&size=20")
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
        settingsStore.current.hikkaToken.takeIf { it.isNotBlank() }?.let {
            reqBuilder.header("auth", it)
        }
        runCatching {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val list = JSONObject(resp.body.string()).optJSONArray("list") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until list.length()) {
                        val obj = list.optJSONObject(i) ?: continue
                        val slug = obj.optString("slug").ifBlank { continue }
                        val remoteId = obj.optLong("mal_id", 0L).takeIf { it > 0L }
                            ?: slug.hashCode().toLong().and(0x7fffffffL)
                        val title = obj.optString("title_ua")
                            .ifBlank { obj.optString("title_en") }
                            .ifBlank { obj.optString("title_ja") }
                        val total = if (mediaType == MediaType.ANIME) {
                            obj.optLong("episodes_total", 0L)
                        } else {
                            obj.optLong("chapters", 0L)
                        }
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = title,
                                coverUrl = obj.optString("image").takeIf { it.isNotBlank() },
                                totalCount = total,
                                siteUrl = "https://hikka.io/$typePath/$slug",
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
        val token = settingsStore.current.hikkaToken
        if (token.isBlank()) return@withContext false
        val typePath = if (mediaType == MediaType.ANIME) "anime" else "manga"
        val hikkaStatus = when (status) {
            2L -> "completed"
            3L -> "on_hold"
            4L -> "dropped"
            5L -> "planned"
            else -> if (mediaType == MediaType.ANIME) "watching" else "reading"
        }
        val progressKey = if (mediaType == MediaType.ANIME) "episodes" else "chapters"
        val payload = JSONObject()
            .put("status", hikkaStatus)
            .put(progressKey, progress.coerceAtLeast(0))
            .apply { if (score > 0.0) put("score", score.toInt().coerceIn(1, 10)) }
            .toString()
        val req = Request.Builder()
            .url("https://api.hikka.io/read/$typePath/$remoteId")
            .header("auth", token)
            .header("Accept", "application/json")
            .put(payload.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

