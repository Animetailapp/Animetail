package eu.kanade.tachiyomi.data.track.komga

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

class KomgaTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.KOMGA,
    name = "Komga",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: KomgaApi by lazy {
        KomgaApi(
            client = client,
            baseUrlProvider = { this.settingsStore.current.komgaUrl },
        )
    }

    override val supportsAnime: Boolean = false
    override val supportsManga: Boolean = true

    override val isLoggedIn: Boolean
        get() = settingsStore.current.komgaUrl.isNotBlank()
    override fun username(): String = settingsStore.current.komgaUsername.ifBlank {
        if (isLoggedIn) "Komga" else ""
    }

    override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(
        1L to LocaleManager.trOrDefault("reading", "Reading"),
        2L to LocaleManager.trOrDefault("completed", "Completed"),
        5L to LocaleManager.trOrDefault("desktop_track_unread", "Unread"),
    )

    private fun Request.Builder.applyKomgaAuth(): Request.Builder = apply {
        val user = settingsStore.current.komgaUsername.trim()
        val pass = settingsStore.current.komgaPassword
        if (user.isNotBlank()) {
            header("Authorization", Credentials.basic(user, pass))
        }
        header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
        header("Accept", "application/json")
    }

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val baseUrl = settingsStore.current.komgaUrl.trim().trimEnd('/')
        if (mediaType != MediaType.MANGA || baseUrl.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val req = Request.Builder()
            .url("$baseUrl/api/v1/series?search=$encoded&size=20")
            .applyKomgaAuth()
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val content = JSONObject(resp.body.string()).optJSONArray("content")
                    ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until content.length()) {
                        val obj = content.optJSONObject(i) ?: continue
                        val seriesId = obj.optString("id").trim()
                        if (seriesId.isEmpty()) continue
                        val remoteId = seriesId.toLongOrNull()
                            ?: seriesId.hashCode().toLong().and(0x7fffffffL)
                        val title = obj.optJSONObject("metadata")?.optString("title")
                            ?.ifBlank { obj.optString("name") }
                            ?: obj.optString("name")
                        if (title.isBlank()) continue
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = title,
                                coverUrl = "$baseUrl/api/v1/series/$seriesId/thumbnail",
                                totalCount = obj.optLong("booksCount", 0L),
                                siteUrl = "$baseUrl/api/v1/series/$seriesId",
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
        val baseUrl = settingsStore.current.komgaUrl.trim().trimEnd('/')
        if (baseUrl.isBlank() || mediaType != MediaType.MANGA) return@withContext false
        val payloadV2 = JSONObject().put("lastBookRead", progress.toDouble()).toString()
        val reqV2 = Request.Builder()
            .url("$baseUrl/api/v2/series/$remoteId/read-progress/tachiyomi")
            .applyKomgaAuth()
            .put(payloadV2.toRequestBody(jsonMime))
            .build()
        val v2Ok = runCatching { client.newCall(reqV2).execute().use { it.isSuccessful } }.getOrDefault(false)
        if (v2Ok) return@withContext true
        val payloadV1 = JSONObject().put("lastBookRead", progress.coerceAtLeast(0)).toString()
        val reqV1 = Request.Builder()
            .url("$baseUrl/api/v1/series/$remoteId/read-progress/tachiyomi")
            .applyKomgaAuth()
            .put(payloadV1.toRequestBody(jsonMime))
            .build()
        runCatching { client.newCall(reqV1).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

