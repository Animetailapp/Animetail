package eu.kanade.tachiyomi.data.track.myanimelist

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

class MyAnimeListTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.MY_ANIME_LIST,
    name = "MyAnimeList",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: MyAnimeListApi by lazy {
        MyAnimeListApi(
            buildAuthenticatedClient(
                MyAnimeListInterceptor(tokenProvider = { this.settingsStore.current.malAccessToken }),
            ),
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = true

    fun statusToApiString(status: Long, isAnime: Boolean = false): String =
        MyAnimeListUtils.localStatusToApi(status, isAnime)
    fun apiStatusToLocal(raw: String?, isAnime: Boolean = false): Long =
        MyAnimeListUtils.apiStatusToLocal(raw, isAnime)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.malAccessToken.isNotBlank()
    override fun username(): String = settingsStore.current.malUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> {
        val token = settingsStore.current.malAccessToken
        if (token.isBlank()) return emptyList()
        return runCatching {
            malService.search(token, mediaType, query).map { item ->
                TrackerSearchResult(
                    trackerId = id,
                    remoteId = item.id,
                    title = item.title,
                    coverUrl = item.coverUrl,
                    totalCount = item.totalCount.toLong(),
                    siteUrl = item.siteUrl,
                    mediaType = mediaType,
                )
            }
        }.getOrDefault(emptyList())
    }

    override suspend fun syncProgress(
        mediaType: MediaType,
        remoteId: Long,
        progress: Int,
        status: Long,
        score: Double,
    ): Boolean {
        val token = settingsStore.current.malAccessToken
        if (token.isBlank()) return false
        val malStatus = when (status) {
            2L -> "completed"
            3L -> "on_hold"
            4L -> "dropped"
            5L -> if (mediaType == MediaType.ANIME) "plan_to_watch" else "plan_to_read"
            else -> if (mediaType == MediaType.ANIME) "watching" else "reading"
        }
        return runCatching {
            malService.updateProgress(token, mediaType, remoteId, progress, malStatus)
            true
        }.getOrDefault(false)
    }

    override suspend fun removeRemote(mediaType: MediaType, remoteId: Long): Boolean = withContext(Dispatchers.IO) {
        val token = settingsStore.current.malAccessToken
        if (token.isBlank()) return@withContext false
        val endpoint = if (mediaType == MediaType.ANIME) "anime" else "manga"
        val req = Request.Builder()
            .url("https://api.myanimelist.net/v2/$endpoint/$remoteId/my_list_status")
            .header("Authorization", "Bearer $token")
            .delete()
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

