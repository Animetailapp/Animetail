package eu.kanade.tachiyomi.data.track.comick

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

class ComickTracker(
    client: OkHttpClient,
    settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
    private val tmdbService: TmdbService,
    private val jsonMime: okhttp3.MediaType,
    private val standardStatusLabelsFn: (MediaType) -> List<Pair<Long, String>>,
) : BaseTracker(
    id = TrackerIds.COMICK,
    name = "Comick",
    dependencies = BaseTracker.defaultDependencies(client, settingsStore),
) {
    val api: ComickApi by lazy {
        ComickApi(
            buildAuthenticatedClient(
                ComickInterceptor(tokenProvider = { this.settingsStore.current.comickToken }),
            ),
        )
    }

    override val supportsAnime: Boolean = true
    override val supportsManga: Boolean = true

    fun parseHid(hid: String): Long = hid.asHidToLong()
    fun apiStatusToLocal(raw: Long): Long = raw.fromApiListStatus()

    override val isLoggedIn: Boolean
        get() = settingsStore.current.comickToken.isNotBlank()
    override fun username(): String = settingsStore.current.comickUsername
    override fun statusLabels(mediaType: MediaType) = standardStatusLabelsFn(mediaType)

    override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
        Dispatchers.IO,
    ) {
        val typeParam = if (mediaType == MediaType.ANIME) "anime" else "manga"
        val encoded = URLEncoder.encode(query.trim().take(100), Charsets.UTF_8)
        val reqBuilder = Request.Builder()
            .url("https://api.comick.dev/integrations/v1/titles?q=$encoded&media_type=$typeParam&limit=20")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .get()
        settingsStore.current.comickToken.takeIf { it.isNotBlank() }?.let {
            reqBuilder.header("Authorization", "Bearer $it")
        }
        runCatching {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val data = JSONObject(resp.body.string()).optJSONArray("data") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val hid = obj.optString("hid").trim()
                        val remoteId = decodeComickHid(hid)
                            ?: obj.optLong("id", 0L).takeIf { it > 0L }
                            ?: continue
                        val title = obj.optString("title").trim()
                        if (title.isEmpty()) continue
                        val slug = obj.optString("slug").ifBlank { hid }
                        val cover = obj.optString("cover_url").takeIf { it.isNotBlank() }
                            ?: obj.optJSONArray("md_covers")
                                ?.optJSONObject(0)
                                ?.optString("b2key")
                                ?.takeIf { it.isNotBlank() }
                                ?.let { "https://meo.comick.pictures/$it" }
                        val total = if (mediaType == MediaType.ANIME) {
                            obj.optLong("total_episodes", 0L)
                        } else {
                            obj.optLong("last_chapter", 0L)
                        }
                        val path = if (mediaType == MediaType.ANIME) "anime" else "comic"
                        add(
                            TrackerSearchResult(
                                trackerId = id,
                                remoteId = remoteId,
                                title = title,
                                coverUrl = cover,
                                totalCount = total,
                                siteUrl = "https://comick.dev/$path/$slug",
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
        val token = settingsStore.current.comickToken
        if (token.isBlank()) return@withContext false
        val hid = encodeComickHid(remoteId) ?: return@withContext false
        val url = "https://api.comick.dev/integrations/v1/me/library/$hid"
        val bodyJson = JSONObject().put("status", status.toInt().coerceIn(1, 5))
        if (progress > 0) {
            bodyJson.put("progress", JSONObject().put("number", progress.toString()))
        }
        if (score > 0.0) {
            bodyJson.put("rating", score.toInt().coerceIn(1, 10))
        }
        val body = bodyJson.toString().toRequestBody(jsonMime)
        val patchReq = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .patch(body)
            .build()
        val patched = runCatching {
            client.newCall(patchReq).execute().use { it.isSuccessful }
        }.getOrDefault(false)
        if (patched) return@withContext true
        val putReq = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .header("Accept", "application/json")
            .put(body)
            .build()
        runCatching { client.newCall(putReq).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    override suspend fun removeRemote(mediaType: MediaType, remoteId: Long): Boolean = withContext(Dispatchers.IO) {
        val token = settingsStore.current.comickToken
        if (token.isBlank()) return@withContext false
        val hid = encodeComickHid(remoteId) ?: return@withContext false
        val req = Request.Builder()
            .url("https://api.comick.dev/integrations/v1/me/library/$hid")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
            .delete(RequestBody.EMPTY)
            .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    private fun decodeComickHid(hid: String): Long? {
        if (hid.length != 8) return null
        return runCatching {
            Base64.getUrlDecoder().decode(hid).fold(0L) { acc, b ->
                (acc shl 8) or (b.toLong() and 0xFF)
            }
        }.getOrNull()
    }

    private fun encodeComickHid(remoteId: Long): String? {
        if (remoteId !in 0L until (1L shl 48)) return null
        val bytes = ByteArray(6) { idx -> (remoteId shr (8 * (5 - idx))).toByte() }
        return Base64.getUrlEncoder().encodeToString(bytes)
    }
}

