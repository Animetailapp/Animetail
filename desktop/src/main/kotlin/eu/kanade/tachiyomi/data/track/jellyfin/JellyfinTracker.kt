package eu.kanade.tachiyomi.data.track.jellyfin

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

class JellyfinTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.JELLYFIN,
    name = "Jellyfin",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: JellyfinApi by lazy {
        JellyfinApi(
            client = buildAuthenticatedClient(
                JellyfinInterceptor(apiKeyProvider = { this.settingsStore.current.jellyfinApiKey }),
            ),
            baseUrlProvider = { this.settingsStore.current.jellyfinUrl },
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = false

    override val isLoggedIn: Boolean
        get() =
            settingsStore.current.jellyfinUrl.isNotBlank() && settingsStore.current.jellyfinApiKey.isNotBlank()

    override fun username(): String = settingsStore.current.jellyfinUsername.ifBlank {
        if (isLoggedIn) "Jellyfin" else ""
    }

    override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(
        1L to LocaleManager.trOrDefault("watching", "Watching"),
        2L to LocaleManager.trOrDefault("completed", "Completed"),
        5L to LocaleManager.trOrDefault("desktop_track_unseen", "Unseen"),
    )

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val baseUrl = settingsStore.current.jellyfinUrl.trim().trimEnd('/')
        val apiKey = settingsStore.current.jellyfinApiKey.trim()
        val userId = settingsStore.current.jellyfinUserId.trim()
        if (mediaType != MediaType.ANIME || baseUrl.isBlank() || apiKey.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val prefix = if (userId.isNotBlank()) "$baseUrl/Users/$userId/Items" else "$baseUrl/Items"
        val req = Request.Builder()
            .url("$prefix?searchTerm=$encoded&IncludeItemTypes=Series,Movie&Recursive=true&Limit=20")
            .header("X-Emby-Token", apiKey)
            .header("Accept", "application/json")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val items = JSONObject(resp.body.string()).optJSONArray("Items") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val itemId = obj.optString("Id").trim()
                        if (itemId.isEmpty()) continue
                        val remoteId = itemId.toLongOrNull()
                            ?: itemId.hashCode().toLong().and(0x7fffffffL)
                        val title = obj.optString("Name").trim()
                        if (title.isEmpty()) continue
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = title,
                                coverUrl = "$baseUrl/Items/$itemId/Images/Primary?api_key=$apiKey",
                                totalCount = obj.optLong("ChildCount", 0L),
                                siteUrl = "$baseUrl/web/index.html#!/details?id=$itemId",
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
        val baseUrl = settingsStore.current.jellyfinUrl.trim().trimEnd('/')
        val apiKey = settingsStore.current.jellyfinApiKey.trim()
        val userId = settingsStore.current.jellyfinUserId.trim()
        if (mediaType != MediaType.ANIME || baseUrl.isBlank() || apiKey.isBlank() || userId.isBlank()) {
            return@withContext false
        }
        val req = Request.Builder()
            .url("$baseUrl/Users/$userId/PlayedItems/$remoteId")
            .header("X-Emby-Token", apiKey)
            .header("Accept", "application/json")
            .post(RequestBody.EMPTY)
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}
