package eu.kanade.tachiyomi.data.track.mangaupdates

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

class MangaUpdatesTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.MANGA_UPDATES,
    name = "MangaUpdates",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: MangaUpdatesApi by lazy {
        MangaUpdatesApi(
            buildAuthenticatedClient(
                MangaUpdatesInterceptor(tokenProvider = { this.settingsStore.current.mangaUpdatesToken }),
            ),
        )
    }

    override val supportsAnime: Boolean = false
    override val supportsManga: Boolean = true

    override val isLoggedIn: Boolean
        get() = settingsStore.current.mangaUpdatesToken.isNotBlank()
    override fun username(): String = settingsStore.current.mangaUpdatesUsername
    override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(
        0L to LocaleManager.trOrDefault("reading", "Reading"),
        1L to LocaleManager.trOrDefault("desktop_track_wish_list", "Wish list"),
        2L to LocaleManager.trOrDefault("completed", "Completed"),
        3L to LocaleManager.trOrDefault("desktop_track_incomplete", "Incomplete"),
        4L to LocaleManager.trOrDefault("on_hold", "On hold"),
    )

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        if (mediaType != MediaType.MANGA) return@withContext emptyList()
        val payload = JSONObject()
            .put("search", query.trim())
            .put("filter_types", JSONArray().put("drama cd").put("novel"))
            .toString()
        val req = Request.Builder()
            .url("https://api.mangaupdates.com/v1/series/search")
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val results = JSONObject(resp.body.string()).optJSONArray("results")
                    ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until results.length()) {
                        val record = results.optJSONObject(i)?.optJSONObject("record") ?: continue
                        val remoteId = record.optLong("series_id", 0L)
                        if (remoteId <= 0L) continue
                        val cover = record.optJSONObject("image")
                            ?.optJSONObject("url")
                            ?.optString("original")
                            ?.takeIf { it.isNotBlank() }
                        val siteUrl = record.optString("url")
                            .ifBlank { "https://www.mangaupdates.com/series.html?id=$remoteId" }
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = record.optString("title"),
                                coverUrl = cover,
                                totalCount = 0L,
                                siteUrl = siteUrl,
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
        val token = settingsStore.current.mangaUpdatesToken
        if (token.isBlank() || mediaType != MediaType.MANGA) return@withContext false
        val item = JSONObject()
            .put("series", JSONObject().put("id", remoteId))
            .put("list_id", status.toInt().coerceIn(0, 4))
            .put("status", JSONObject().put("chapter", progress.coerceAtLeast(0)))
        val body = JSONArray().put(item).toString().toRequestBody(jsonMime)
        val req = Request.Builder()
            .url("https://api.mangaupdates.com/v1/lists/series/update")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .post(body)
            .build()
        val updated = runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        if (!updated) {
            val addReq = Request.Builder()
                .url("https://api.mangaupdates.com/v1/lists/series")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .post(body)
                .build()
            runCatching { client.newCall(addReq).execute().use { it.isSuccessful } }.getOrDefault(false)
        } else {
            if (score > 0.0) {
                val ratingBody = JSONObject().put("rating", score.coerceIn(0.0, 10.0)).toString()
                val ratingReq = Request.Builder()
                    .url("https://api.mangaupdates.com/v1/series/$remoteId/rating")
                    .header("Authorization", "Bearer $token")
                    .put(ratingBody.toRequestBody(jsonMime))
                    .build()
                runCatching { client.newCall(ratingReq).execute().close() }
            }
            true
        }
    }

    override suspend fun removeRemote(mediaType: MediaType, remoteId: Long): Boolean = withContext(Dispatchers.IO) {
        val token = settingsStore.current.mangaUpdatesToken
        if (token.isBlank()) return@withContext false
        val payload = JSONArray().put(remoteId).toString()
        val req = Request.Builder()
            .url("https://api.mangaupdates.com/v1/lists/series/delete")
            .header("Authorization", "Bearer $token")
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

