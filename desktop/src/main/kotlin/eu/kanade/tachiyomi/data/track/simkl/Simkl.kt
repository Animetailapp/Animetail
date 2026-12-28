package eu.kanade.tachiyomi.data.track.simkl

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

class SimklTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.SIMKL,
    name = "Simkl",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: SimklApi by lazy {
        SimklApi(
            buildAuthenticatedClient(
                SimklInterceptor(
                    clientId = UnifiedTrackerManager.SIMKL_CLIENT_ID,
                    tokenProvider = { this.settingsStore.current.simklToken },
                ),
            ),
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = false

    fun statusToApiString(status: Long): String = toApiStatus(status)
    fun apiStatusToLocal(raw: String?): Long = toTrackStatus(raw)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.simklToken.isNotBlank()
    override fun username(): String = settingsStore.current.simklUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        if (mediaType != MediaType.ANIME) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val req = Request.Builder()
            .url("https://api.simkl.com/search/anime?q=$encoded&client_id=$UnifiedTrackerManager.SIMKL_CLIENT_ID")
            .header("simkl-api-key", UnifiedTrackerManager.SIMKL_CLIENT_ID)
            .header("Accept", "application/json")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val arr = JSONArray(resp.body.string())
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val ids = obj.optJSONObject("ids")
                        val remoteId = ids?.optLong("simkl_id", 0L)
                            ?.takeIf { it > 0L }
                            ?: ids?.optLong("simkl", 0L)
                            ?: 0L
                        if (remoteId <= 0L) continue
                        val poster = obj.optString("poster").takeIf { it.isNotBlank() }
                        val slug = ids?.optString("slug").orEmpty()
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = obj.optString("title"),
                                coverUrl = poster?.let { "https://simkl.in/posters/${it}_m.jpg" },
                                totalCount = obj.optLong("ep_count", 0L),
                                siteUrl = if (slug.isNotBlank()) {
                                    "https://simkl.com/anime/$remoteId/$slug"
                                } else {
                                    "https://simkl.com/anime/$remoteId"
                                },
                                mediaType = MediaType.ANIME,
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
        val token = settingsStore.current.simklToken
        if (token.isBlank() || mediaType != MediaType.ANIME) return@withContext false
        val simklStatus = when (status) {
            2L -> "completed"
            3L -> "hold"
            4L -> "dropped"
            5L -> "plantowatch"
            else -> "watching"
        }
        val listPayload = JSONObject().put(
            "shows",
            JSONArray().put(
                JSONObject()
                    .put("ids", JSONObject().put("simkl", remoteId))
                    .put("to", simklStatus),
            ),
        ).toString()
        val listReq = Request.Builder()
            .url("https://api.simkl.com/sync/add-to-list")
            .header("Authorization", "Bearer $token")
            .header("simkl-api-key", UnifiedTrackerManager.SIMKL_CLIENT_ID)
            .header("Accept", "application/json")
            .post(listPayload.toRequestBody(jsonMime))
            .build()
        val listOk = runCatching { client.newCall(listReq).execute().use { it.isSuccessful } }.getOrDefault(false)
        if (progress > 0) {
            val episodes = JSONArray()
            for (ep in 1..progress) {
                episodes.put(JSONObject().put("number", ep))
            }
            val histPayload = JSONObject().put(
                "shows",
                JSONArray().put(
                    JSONObject()
                        .put("ids", JSONObject().put("simkl", remoteId))
                        .put("episodes", episodes),
                ),
            ).toString()
            val histReq = Request.Builder()
                .url("https://api.simkl.com/sync/history")
                .header("Authorization", "Bearer $token")
                .header("simkl-api-key", UnifiedTrackerManager.SIMKL_CLIENT_ID)
                .header("Accept", "application/json")
                .post(histPayload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(histReq).execute().close() }
        }
        if (score > 0.0) {
            val ratingPayload = JSONObject().put(
                "shows",
                JSONArray().put(
                    JSONObject()
                        .put("ids", JSONObject().put("simkl", remoteId))
                        .put("rating", score.toInt().coerceIn(1, 10)),
                ),
            ).toString()
            val ratingReq = Request.Builder()
                .url("https://api.simkl.com/sync/ratings")
                .header("Authorization", "Bearer $token")
                .header("simkl-api-key", UnifiedTrackerManager.SIMKL_CLIENT_ID)
                .post(ratingPayload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(ratingReq).execute().close() }
        }
        listOk
    }
}

