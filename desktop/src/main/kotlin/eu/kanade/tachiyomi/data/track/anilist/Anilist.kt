package eu.kanade.tachiyomi.data.track.anilist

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

class AniListTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.ANILIST,
    name = "AniList",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: AnilistApi by lazy {
        AnilistApi(
            client = buildAuthenticatedClient(
                AnilistInterceptor(
                    tokenProvider = { this.settingsStore.current.anilistToken },
                    userAgent = UnifiedTrackerManager.DESKTOP_USER_AGENT,
                ),
            ),
            json = dependencies.json,
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = true

    fun statusToApiString(status: Long): String = AnilistUtils.localStatusToMediaListStatus(status)
    fun apiStatusToLocal(raw: String?): Long = AnilistUtils.mediaListStatusToLocal(raw)

    override val isLoggedIn: Boolean
        get() = settingsStore.current.anilistToken.isNotBlank()
    override fun username(): String = settingsStore.current.anilistUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> =
        aniListService.searchMedia(mediaType, query).map { item ->
            TrackerSearchResult(
                trackerId = id,
                remoteId = item.id,
                title = item.title,
                coverUrl = item.coverUrl,
                totalCount = (item.episodesOrChapters ?: 0).toLong(),
                siteUrl = item.siteUrl,
                mediaType = mediaType,
            )
        }

    override suspend fun syncProgress(
        mediaType: MediaType,
        remoteId: Long,
        progress: Int,
        status: Long,
        score: Double,
    ): Boolean {
        val token = settingsStore.current.anilistToken
        if (token.isBlank()) return false
        val alStatus = when (status) {
            2L -> "COMPLETED"
            3L -> "PAUSED"
            4L -> "DROPPED"
            5L -> "PLANNING"
            else -> "CURRENT"
        }
        return runCatching {
            aniListService.syncProgress(
                token = token,
                mediaId = remoteId,
                progress = progress,
                status = alStatus,
                score = score.takeIf { it > 0.0 },
            )
            true
        }.getOrDefault(false)
    }
}

