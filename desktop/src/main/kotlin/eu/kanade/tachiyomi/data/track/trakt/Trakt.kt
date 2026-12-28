package eu.kanade.tachiyomi.data.track.trakt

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

class TraktTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.TRAKT,
    name = "Trakt",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: TraktApi by lazy {
        TraktApi(
            buildAuthenticatedClient(
                TraktInterceptor(
                    clientId = UnifiedTrackerManager.TRAKT_CLIENT_ID,
                    tokenProvider = { this.settingsStore.current.traktToken },
                ),
            ),
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = false

    override val isLoggedIn: Boolean
        get() = settingsStore.current.traktToken.isNotBlank()
    override fun username(): String = settingsStore.current.traktUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        if (mediaType != MediaType.ANIME) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val req = Request.Builder()
            .url("https://api.trakt.tv/search/show,movie?extended=full,images&limit=15&query=$encoded")
            .header("Accept", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", UnifiedTrackerManager.TRAKT_CLIENT_ID)
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val arr = JSONArray(resp.body.string())
                buildList {
                    for (i in 0 until arr.length()) {
                        val row = arr.optJSONObject(i) ?: continue
                        val type = row.optString("type")
                        val obj = row.optJSONObject(type) ?: continue
                        val ids = obj.optJSONObject("ids") ?: continue
                        val remoteId = ids.optLong("trakt", 0L)
                        if (remoteId <= 0L) continue
                        val slug = ids.optString("slug").ifBlank { remoteId.toString() }
                        val pathType = if (type == "movie") "movies" else "shows"
                        val posterRaw = obj.optJSONObject("images")
                            ?.optJSONArray("poster")
                            ?.optString(0)
                            ?.takeIf { it.isNotBlank() }
                        val coverUrl = posterRaw?.let { if (it.startsWith("http")) it else "https://$it" }
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = obj.optString("title"),
                                coverUrl = coverUrl,
                                totalCount = obj.optLong("aired_episodes", 0L),
                                siteUrl = "https://trakt.tv/$pathType/$slug",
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
        val token = settingsStore.current.traktToken
        if (token.isBlank() || mediaType != MediaType.ANIME) return@withContext false
        val showObj = JSONObject().put("ids", JSONObject().put("trakt", remoteId))
        if (progress > 0) {
            val epArr = JSONArray()
            for (ep in 1..progress) {
                epArr.put(JSONObject().put("number", ep))
            }
            showObj.put("seasons", JSONArray().put(JSONObject().put("number", 1).put("episodes", epArr)))
        }
        val payload = JSONObject().put("shows", JSONArray().put(showObj)).toString()
        val req = Request.Builder()
            .url("https://api.trakt.tv/sync/history")
            .header("Authorization", "Bearer $token")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", UnifiedTrackerManager.TRAKT_CLIENT_ID)
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
            .build()
        val ok = runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        if (score > 0.0) {
            val ratingPayload = JSONObject().put(
                "shows",
                JSONArray().put(
                    JSONObject()
                        .put("ids", JSONObject().put("trakt", remoteId))
                        .put("rating", score.toInt().coerceIn(1, 10)),
                ),
            ).toString()
            val ratingReq = Request.Builder()
                .url("https://api.trakt.tv/sync/ratings")
                .header("Authorization", "Bearer $token")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", UnifiedTrackerManager.TRAKT_CLIENT_ID)
                .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
                .post(ratingPayload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(ratingReq).execute().close() }
        }
        ok
    }
}

