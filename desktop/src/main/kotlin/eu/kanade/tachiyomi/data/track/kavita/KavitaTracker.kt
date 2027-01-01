package eu.kanade.tachiyomi.data.track.kavita

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.track.AniListService
import com.animetail.desktop.track.DesktopTracker
import com.animetail.desktop.track.MyAnimeListService
import com.animetail.desktop.track.TmdbService
import com.animetail.desktop.track.TrackerSearchResult
import com.animetail.desktop.track.UnifiedTrackerManager
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.data.track.BaseTracker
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

class KavitaTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.KAVITA,
    name = "Kavita",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: KavitaApi by lazy {
        KavitaApi(
            client = buildAuthenticatedClient(
                KavitaInterceptor(tokenProvider = { this.settingsStore.current.kavitaApiKey }),
            ),
            baseUrlProvider = { this.settingsStore.current.kavitaUrl },
        )
    }

    override val supportsAnime: Boolean = false
    override val supportsManga: Boolean = true

    override val isLoggedIn: Boolean
        get() =
            settingsStore.current.kavitaUrl.isNotBlank() && settingsStore.current.kavitaApiKey.isNotBlank()

    override fun username(): String = settingsStore.current.kavitaUsername.ifBlank {
        if (isLoggedIn) "Kavita" else ""
    }

    override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(
        1L to LocaleManager.trOrDefault("reading", "Reading"),
        2L to LocaleManager.trOrDefault("completed", "Completed"),
        5L to LocaleManager.trOrDefault("desktop_track_unread", "Unread"),
    )

    private fun authenticateKavita(baseUrl: String, apiKey: String): String? {
        val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8)
        val req = Request.Builder()
            .url("$baseUrl/api/Plugin/authenticate?apiKey=$encodedKey&pluginName=Tachiyomi-Kavita")
            .header("Accept", "application/json")
            .post("{}".toRequestBody(jsonMime))
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else JSONObject(resp.body.string()).optString("token").ifBlank { null }
            }
        }.getOrNull()
    }

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val baseUrl = settingsStore.current.kavitaUrl.trim().trimEnd('/')
        val apiKey = settingsStore.current.kavitaApiKey.trim()
        if (mediaType != MediaType.MANGA || baseUrl.isBlank() || apiKey.isBlank()) return@withContext emptyList()
        val jwt = authenticateKavita(baseUrl, apiKey) ?: return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8)
        val req = Request.Builder()
            .url("$baseUrl/api/Search/search?queryString=$encoded")
            .header("Authorization", "Bearer $jwt")
            .header("Accept", "application/json")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val series = JSONObject(resp.body.string()).optJSONArray("series") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until series.length()) {
                        val obj = series.optJSONObject(i) ?: continue
                        val seriesId = obj.optLong("seriesId", 0L)
                        if (seriesId <= 0L) continue
                        val title = obj.optString("name").trim()
                        if (title.isEmpty()) continue
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = seriesId,
                                title = title,
                                coverUrl = "$baseUrl/api/image/series-cover?seriesId=$seriesId&apiKey=$encodedKey",
                                totalCount = 0L,
                                siteUrl = "$baseUrl/api/Series/$seriesId",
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
        val baseUrl = settingsStore.current.kavitaUrl.trim().trimEnd('/')
        val apiKey = settingsStore.current.kavitaApiKey.trim()
        if (mediaType != MediaType.MANGA || baseUrl.isBlank() || apiKey.isBlank()) return@withContext false
        val jwt = authenticateKavita(baseUrl, apiKey) ?: return@withContext false
        val url = "$baseUrl/api/Tachiyomi/mark-chapter-until-as-read" +
            "?seriesId=$remoteId&chapterNumber=${progress.coerceAtLeast(0)}"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $jwt")
            .header("Accept", "application/json")
            .post("{}".toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}
