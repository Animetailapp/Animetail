package eu.kanade.tachiyomi.data.track.tmdb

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

class TmdbTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.TMDB,
    name = "TMDB",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: TmdbApi by lazy {
        TmdbApi(
            client = client,
            apiKeyProvider = { this.settingsStore.current.tmdbApiKey },
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = false

    override val isLoggedIn: Boolean
        get() = settingsStore.current.tmdbApiKey.isNotBlank()
    override fun username(): String = settingsStore.current.tmdbUsername.ifBlank {
        if (isLoggedIn) "API Key" else ""
    }

    override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(
        1L to LocaleManager.trOrDefault("desktop_track_linked", "Linked"),
        2L to LocaleManager.trOrDefault("completed", "Completed"),
        5L to LocaleManager.trOrDefault("desktop_track_in_list", "In list"),
    )

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> {
        if (mediaType != MediaType.ANIME) return emptyList()
        return tmdbService.searchMulti(query).map { item ->
            val pathType = if (item.mediaType == "movie") "movie" else "tv"
            TrackerSearchResult(
                trackerId = id,
                remoteId = item.id,
                title = item.title,
                coverUrl = item.coverUrl,
                totalCount = 0L,
                siteUrl = "https://www.themoviedb.org/$pathType/${item.id}",
                mediaType = MediaType.ANIME,
            )
        }
    }

    override suspend fun syncProgress(
        mediaType: MediaType,
        remoteId: Long,
        progress: Int,
        status: Long,
        score: Double,
    ): Boolean = withContext(Dispatchers.IO) {
        val apiKey = settingsStore.current.tmdbApiKey.trim()
        val sessionId = settingsStore.current.tmdbSessionId.trim()
        if (apiKey.isBlank() || sessionId.isBlank() || score <= 0.0) return@withContext apiKey.isNotBlank()
        val payload = JSONObject().put("value", score.coerceIn(0.5, 10.0)).toString()
        val req = Request.Builder()
            .url("https://api.themoviedb.org/3/tv/$remoteId/rating?api_key=$apiKey&session_id=$sessionId")
            .header("Accept", "application/json")
            .post(payload.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

