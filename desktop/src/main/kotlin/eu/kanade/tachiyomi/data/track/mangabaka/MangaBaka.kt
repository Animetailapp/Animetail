package eu.kanade.tachiyomi.data.track.mangabaka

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

class MangaBakaTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.MANGA_BAKA,
    name = "MangaBaka",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: MangaBakaApi by lazy {
        MangaBakaApi(
            buildAuthenticatedClient(
                MangaBakaInterceptor(tokenProvider = { this.settingsStore.current.mangaBakaToken }),
            ),
        )
    }

    override val supportsAnime: Boolean = false
    override val supportsManga: Boolean = true

    fun statusToApiState(status: Long): String = MangaBakaUtils.localStatusToApiState(status)
    fun apiStateToLocal(state: String?): Long = MangaBakaUtils.apiStateToLocal(state)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.mangaBakaToken.isNotBlank()
    override fun username(): String = settingsStore.current.mangaBakaUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        if (mediaType != MediaType.MANGA) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val req = Request.Builder()
            .url("https://api.mangabaka.org/v1/series/search?q=$encoded&type_not=novel")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val data = JSONObject(resp.body.string()).optJSONArray("data") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val remoteId = obj.optLong("id", 0L)
                        if (remoteId <= 0L) continue
                        val title = obj.optString("title")
                            .ifBlank { obj.optString("romanized_title") }
                            .ifBlank { obj.optString("native_title") }
                            .trim()
                        if (title.isEmpty()) continue
                        val coverObj = obj.optJSONObject("cover")
                        val cover = coverObj?.optJSONObject("x250")?.optString("x1")
                            ?.takeIf { it.isNotBlank() }
                            ?: coverObj?.optJSONObject("raw")?.optString("url")
                                ?.takeIf { it.isNotBlank() }
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = title,
                                coverUrl = cover,
                                totalCount = obj.optLong("total_chapters", 0L),
                                siteUrl = "https://mangabaka.org/$remoteId",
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
        val token = settingsStore.current.mangaBakaToken
        if (token.isBlank() || mediaType != MediaType.MANGA) return@withContext false
        val apiState = when (status) {
            2L -> "completed"
            3L -> "paused"
            4L -> "dropped"
            5L -> "plan_to_read"
            else -> "reading"
        }
        val payload = JSONObject()
            .put("state", apiState)
            .put("is_private", false)
        if (progress > 0) {
            payload.put("progress_chapter", progress.toDouble())
        }
        if (score > 0.0) {
            payload.put("rating", (score * 10.0).toInt().coerceIn(0, 100))
        }
        val body = payload.toString().toRequestBody(jsonMime)
        val url = "https://api.mangabaka.org/v1/my/library/$remoteId"
        val putReq = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .put(body)
            .build()
        val updated = runCatching {
            client.newCall(putReq).execute().use { it.isSuccessful }
        }.getOrDefault(false)
        if (updated) return@withContext true
        val postReq = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .post(body)
            .build()
        runCatching { client.newCall(postReq).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    override suspend fun removeRemote(mediaType: MediaType, remoteId: Long): Boolean = withContext(Dispatchers.IO) {
        val token = settingsStore.current.mangaBakaToken
        if (token.isBlank()) return@withContext false
        val req = Request.Builder()
            .url("https://api.mangabaka.org/v1/my/library/$remoteId")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .delete()
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

