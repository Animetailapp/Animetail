package eu.kanade.tachiyomi.data.track.shikimori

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

class ShikimoriTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.SHIKIMORI,
    name = "Shikimori",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: ShikimoriApi by lazy {
        ShikimoriApi(
            buildAuthenticatedClient(
                ShikimoriInterceptor(
                    tokenProvider = { this.settingsStore.current.shikimoriToken },
                    userAgent = UnifiedTrackerManager.DESKTOP_USER_AGENT,
                ),
            ),
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = true

    fun statusToApiString(status: Long, isAnime: Boolean = false): String =
        ShikimoriUtils.localStatusToApi(status, isAnime)
    fun apiStatusToLocal(raw: String?): Long = ShikimoriUtils.apiStatusToLocal(raw)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.shikimoriToken.isNotBlank()
    override fun username(): String = settingsStore.current.shikimoriUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val endpoint = if (mediaType == MediaType.ANIME) "animes" else "mangas"
        val countField = if (mediaType == MediaType.ANIME) "episodes" else "chapters"
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val reqBuilder = Request.Builder()
            .url("https://shikimori.one/api/$endpoint?search=$encoded&limit=15")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .get()
        settingsStore.current.shikimoriToken.takeIf { it.isNotBlank() }?.let {
            reqBuilder.header("Authorization", "Bearer $it")
        }
        runCatching {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val arr = JSONArray(resp.body.string())
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val remoteId = obj.optLong("id", 0L)
                        if (remoteId <= 0L) continue
                        val relImage = obj.optJSONObject("image")?.optString("original")
                        val coverUrl = relImage?.takeIf { it.isNotBlank() }?.let {
                            if (it.startsWith("http")) it else "https://shikimori.one$it"
                        }
                        val relUrl = obj.optString("url")
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = obj.optString("name"),
                                coverUrl = coverUrl,
                                totalCount = obj.optLong(countField, 0L),
                                siteUrl = if (relUrl.startsWith("http")) relUrl else "https://shikimori.one$relUrl",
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
        val token = settingsStore.current.shikimoriToken
        if (token.isBlank()) return@withContext false
        val userId = fetchShikimoriUserId(token) ?: return@withContext false
        val targetType = if (mediaType == MediaType.ANIME) "Anime" else "Manga"
        val progressKey = if (mediaType == MediaType.ANIME) "episodes" else "chapters"
        val shikiStatus = when (status) {
            2L -> "completed"
            3L -> "on_hold"
            4L -> "dropped"
            5L -> "planned"
            else -> "watching"
        }
        val userRate = JSONObject()
            .put("user_id", userId)
            .put("target_id", remoteId)
            .put("target_type", targetType)
            .put("status", shikiStatus)
            .put(progressKey, progress.coerceAtLeast(0))
        if (score > 0.0) {
            userRate.put("score", score.toInt().coerceIn(0, 10))
        }
        val payload = JSONObject().put("user_rate", userRate).toString()
        val req = Request.Builder()
            .url("https://shikimori.one/api/v2/user_rates")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    override suspend fun removeRemote(mediaType: MediaType, remoteId: Long): Boolean = withContext(Dispatchers.IO) {
        val token = settingsStore.current.shikimoriToken
        if (token.isBlank()) return@withContext false
        val req = Request.Builder()
            .url("https://shikimori.one/api/v2/user_rates/$remoteId")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .delete()
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    private fun fetchShikimoriUserId(token: String): Long? {
        val req = Request.Builder()
            .url("https://shikimori.one/api/users/whoami")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else JSONObject(resp.body.string()).optLong("id").takeIf { it > 0L }
            }
        }.getOrNull()
    }
}

