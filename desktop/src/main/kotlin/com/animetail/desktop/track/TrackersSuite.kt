package com.animetail.desktop.track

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
import eu.kanade.tachiyomi.data.track.anilist.AniListTracker
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeListTracker
import eu.kanade.tachiyomi.data.track.kitsu.KitsuTracker
import eu.kanade.tachiyomi.data.track.shikimori.ShikimoriTracker
import eu.kanade.tachiyomi.data.track.bangumi.BangumiTracker
import eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdatesTracker
import eu.kanade.tachiyomi.data.track.simkl.SimklTracker
import eu.kanade.tachiyomi.data.track.trakt.TraktTracker
import eu.kanade.tachiyomi.data.track.hikka.HikkaTracker
import eu.kanade.tachiyomi.data.track.tmdb.TmdbTracker
import eu.kanade.tachiyomi.data.track.comick.ComickTracker
import eu.kanade.tachiyomi.data.track.mangabaka.MangaBakaTracker
import eu.kanade.tachiyomi.data.track.komga.KomgaTracker
import eu.kanade.tachiyomi.data.track.kavita.KavitaTracker
import eu.kanade.tachiyomi.data.track.suwayomi.SuwayomiTracker
import eu.kanade.tachiyomi.data.track.jellyfin.JellyfinTracker

data class CastMember(
    val name: String,
    val role: String = "",
    val character: String = "",
    val imageUrl: String? = null,
)

data class TmdbMediaItem(
    val id: Long,
    val title: String,
    val mediaType: String,
    val coverUrl: String?,
    val backdropUrl: String?,
    val overview: String?,
    val voteAverage: Double?,
    val releaseDate: String?,
)

class TmdbService(
    private val client: OkHttpClient,
    private val apiKeyProvider: () -> String,
) {
    suspend fun fetchTrendingMovies(): List<TmdbMediaItem> = fetchTrending("movie")

    suspend fun fetchTrendingTv(): List<TmdbMediaItem> = fetchTrending("tv")

    suspend fun searchMulti(query: String): List<TmdbMediaItem> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank() || query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
        val url = "$API_BASE/search/multi?api_key=$apiKey&query=$encoded&include_adult=false"
        runCatching {
            executeGetJson(url)?.optJSONArray("results")?.toTmdbMediaItems().orEmpty()
                .filter { it.mediaType == "movie" || it.mediaType == "tv" }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchCredits(isMovie: Boolean, tmdbId: Long): List<CastMember> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank() || tmdbId <= 0L) return@withContext emptyList()
        val segment = if (isMovie) "movie" else "tv"
        val url = "$API_BASE/$segment/$tmdbId/credits?api_key=$apiKey"
        runCatching {
            val root = executeGetJson(url) ?: return@withContext emptyList()
            val castArr = root.optJSONArray("cast") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until castArr.length().coerceAtMost(24)) {
                    val obj = castArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    val profile = obj.optString("profile_path").takeIf { it.isNotBlank() && it != "null" }
                    add(
                        CastMember(
                            name = name,
                            role = obj.optString("known_for_department").trim(),
                            character = obj.optString("character").trim(),
                            imageUrl = profile?.let { "$IMAGE_BASE/w185$it" },
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchTrending(type: String): List<TmdbMediaItem> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank()) return@withContext emptyList()
        val url = "$API_BASE/trending/$type/week?api_key=$apiKey"
        runCatching {
            executeGetJson(url)?.optJSONArray("results")?.toTmdbMediaItems(defaultType = type).orEmpty()
        }.getOrDefault(emptyList())
    }

    private fun executeGetJson(url: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body.string()
            if (body.isBlank()) null else JSONObject(body)
        }
    }

    private fun JSONArray.toTmdbMediaItems(defaultType: String = "movie"): List<TmdbMediaItem> = buildList {
        for (i in 0 until length()) {
            val obj = optJSONObject(i) ?: continue
            val id = obj.optLong("id", 0L)
            if (id <= 0L) continue
            val mediaType = obj.optString("media_type").ifBlank { defaultType }
            val title = obj.optString("title")
                .ifBlank { obj.optString("name") }
                .ifBlank { obj.optString("original_title") }
                .ifBlank { obj.optString("original_name") }
                .trim()
            if (title.isEmpty()) continue
            val posterPath = obj.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
            val backdropPath = obj.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }
            val overview = obj.optString("overview").trim().ifBlank { null }
            val voteAvg = if (obj.isNull("vote_average")) null else obj.optDouble("vote_average")
            val releaseDate = obj.optString("release_date")
                .ifBlank { obj.optString("first_air_date") }
                .trim()
                .ifBlank { null }
            add(
                TmdbMediaItem(
                    id = id,
                    title = title,
                    mediaType = mediaType,
                    coverUrl = posterPath?.let { "$IMAGE_BASE/w500$it" },
                    backdropUrl = backdropPath?.let { "$IMAGE_BASE/w1280$it" },
                    overview = overview,
                    voteAverage = voteAvg,
                    releaseDate = releaseDate,
                ),
            )
        }
    }

    companion object {
        private const val API_BASE = "https://api.themoviedb.org/3"
        private const val IMAGE_BASE = "https://image.tmdb.org/t/p"
    }
}

class AniSkipService(private val client: OkHttpClient) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchSkipTimes(malId: Long, episodeNumber: Double): List<TimeStamp> = withContext(Dispatchers.IO) {
        if (malId <= 0L || episodeNumber <= 0.0) return@withContext emptyList()
        val epInt = floor(episodeNumber).toInt().coerceAtLeast(1)
        val url = "https://api.aniskip.com/v2/skip-times/$malId/$epInt" +
            "?types[]=op&types[]=ed&types[]=recap&types[]=mixed-op&episodeLength=0"
        runCatching {
            val req = Request.Builder().url(url).header("Accept", "application/json").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val root = JSONObject(resp.body.string())
                if (!root.optBoolean("found", false)) return@withContext emptyList()
                val results = root.optJSONArray("results") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until results.length()) {
                        val item = results.optJSONObject(i) ?: continue
                        val interval = item.optJSONObject("interval") ?: continue
                        val start = interval.optDouble("startTime", -1.0)
                        val end = interval.optDouble("endTime", -1.0)
                        if (start < 0.0 || end <= start) continue
                        val skipType = item.optString("skipType").lowercase()
                        val (label, chapterType) = when (skipType) {
                            "op" -> "Opening" to ChapterType.Opening
                            "ed" -> "Ending" to ChapterType.Ending
                            "recap" -> "Recap" to ChapterType.Recap
                            "mixed-op" -> "Mixed Opening" to ChapterType.MixedOp
                            else -> "Skip" to ChapterType.Other
                        }
                        add(
                            TimeStamp(
                                start = start,
                                end = end,
                                name = label,
                                type = chapterType,
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun resolveMalIdFromTitle(title: String): Long? = withContext(Dispatchers.IO) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return@withContext null
        runCatching {
            val gql = """
                query (${'$'}search: String) {
                  Media(search: ${'$'}search, type: ANIME) {
                    idMal
                  }
                }
            """.trimIndent()
            val payload = JSONObject()
                .put("query", gql)
                .put("variables", JSONObject().put("search", cleaned))
                .toString()
            val req = Request.Builder()
                .url("https://graphql.anilist.co/")
                .post(payload.toRequestBody(jsonMediaType))
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val media = JSONObject(resp.body.string())
                    .optJSONObject("data")
                    ?.optJSONObject("Media")
                    ?: return@withContext null
                if (media.isNull("idMal")) null else media.optLong("idMal").takeIf { it > 0L }
            }
        }.getOrNull()
    }
}

data class TrackerSearchResult(
    val trackerId: Long,
    val remoteId: Long,
    val title: String,
    val coverUrl: String?,
    val totalCount: Long,
    val siteUrl: String,
    val mediaType: MediaType,
)

interface DesktopTracker {
    val id: Long
    val name: String
    val supportsAnime: Boolean
    val supportsManga: Boolean
    val isLoggedIn: Boolean
    fun username(): String
    fun statusLabels(mediaType: MediaType): List<Pair<Long, String>>
    suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult>
    suspend fun syncProgress(
        mediaType: MediaType,
        remoteId: Long,
        progress: Int,
        status: Long = 1L,
        score: Double = 0.0,
    ): Boolean

    suspend fun removeRemote(mediaType: MediaType, remoteId: Long): Boolean = false
}

class UnifiedTrackerManager(
    private val client: OkHttpClient,
    private val settingsStore: SettingsStore,
    private val aniListService: AniListService,
    private val malService: MyAnimeListService,
) {
    private val jsonMime = "application/json; charset=utf-8".toMediaType()
    val tmdbService = TmdbService(client) { settingsStore.current.tmdbApiKey }
    val aniSkipService = AniSkipService(client)

    val trackers: List<DesktopTracker> = listOf(
        AniListTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        MyAnimeListTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        KitsuTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
        ShikimoriTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        BangumiTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        KomgaTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
        MangaUpdatesTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        KavitaTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
        SuwayomiTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        HikkaTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
        ComickTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
        MangaBakaTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        SimklTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
        JellyfinTracker(
            client,
            settingsStore,
            aniListService,
            malService,
            tmdbService,
            jsonMime,
            ::standardStatusLabels,
        ),
        TmdbTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
        TraktTracker(client, settingsStore, aniListService, malService, tmdbService, jsonMime, ::standardStatusLabels),
    )

    fun trackerById(id: Long): DesktopTracker? = trackers.firstOrNull { it.id == id }

    fun loggedInTrackers(mediaType: MediaType): List<DesktopTracker> = trackers.filter { tracker ->
        val supported = if (mediaType == MediaType.ANIME) tracker.supportsAnime else tracker.supportsManga
        supported && tracker.isLoggedIn
    }

    suspend fun loginKitsu(email: String, password: String): String = withContext(Dispatchers.IO) {
        val form = FormBody.Builder()
            .add("grant_type", "password")
            .add("username", email.trim())
            .add("password", password)
            .add("client_id", KITSU_CLIENT_ID)
            .add("client_secret", KITSU_CLIENT_SECRET)
            .build()
        val req = Request.Builder().url("https://kitsu.app/api/oauth/token").post(form).build()
        val token = client.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) error("Kitsu OAuth HTTP ${resp.code}: $body")
            JSONObject(body).getString("access_token")
        }
        val gqlPayload = JSONObject()
            .put("query", "query { currentAccount { profile { name } } }")
            .toString()
        val userReq = Request.Builder()
            .url("https://kitsu.app/api/graphql")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .post(gqlPayload.toRequestBody(jsonMime))
            .build()
        val userName = client.newCall(userReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                email.trim()
            } else {
                JSONObject(resp.body.string())
                    .optJSONObject("data")
                    ?.optJSONObject("currentAccount")
                    ?.optJSONObject("profile")
                    ?.optString("name")
                    ?.ifBlank { email.trim() }
                    ?: email.trim()
            }
        }
        settingsStore.update {
            it.copy(appExtra = it.appExtra.copy(kitsuToken = token, kitsuUsername = userName))
        }
        userName
    }

    suspend fun loginMangaUpdates(username: String, password: String): String = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("username", username.trim())
            .put("password", password)
            .toString()
        val req = Request.Builder()
            .url("https://api.mangaupdates.com/v1/account/login")
            .header("Accept", "application/json")
            .put(payload.toRequestBody(jsonMime))
            .build()
        val token = client.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) error("MangaUpdates HTTP ${resp.code}: $body")
            val ctx = JSONObject(body).optJSONObject("context")
                ?: error(
                    LocaleManager.trOrDefault(
                        "desktop_err_mu_context",
                        "MangaUpdates response missing session context",
                    ),
                )
            ctx.getString("session_token")
        }
        val profileReq = Request.Builder()
            .url("https://api.mangaupdates.com/v1/account/profile")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get()
            .build()
        val resolvedName = client.newCall(profileReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                username.trim()
            } else {
                JSONObject(resp.body.string()).optString("username").ifBlank { username.trim() }
            }
        }
        settingsStore.update {
            it.copy(appExtra = it.appExtra.copy(mangaUpdatesToken = token, mangaUpdatesUsername = resolvedName))
        }
        resolvedName
    }

    internal fun standardStatusLabels(mediaType: MediaType): List<Pair<Long, String>> {
        val current = if (mediaType == MediaType.ANIME) {
            LocaleManager.trOrDefault("watching", "Watching")
        } else {
            LocaleManager.trOrDefault("reading", "Reading")
        }
        val plan = if (mediaType == MediaType.ANIME) {
            LocaleManager.trOrDefault("plan_to_watch", "Plan to watch")
        } else {
            LocaleManager.trOrDefault("plan_to_read", "Plan to read")
        }
        return listOf(
            1L to current,
            2L to LocaleManager.trOrDefault("completed", "Completed"),
            3L to LocaleManager.trOrDefault("on_hold", "On hold"),
            4L to LocaleManager.trOrDefault("dropped", "Dropped"),
            5L to plan,
        )
    }


    companion object {
        const val DESKTOP_USER_AGENT = "Animetail-Desktop/0.21.2"
        const val KITSU_CLIENT_ID = "dd031b32d2f56c990b1425efe6c42ad847e7fe3ab46bf1299f05ecd856bdb7dd"
        const val KITSU_CLIENT_SECRET = "54d7307928f63414defd96399fc31ba847961ceaecef3a5fd93144e960c0e151"
        const val SIMKL_CLIENT_ID = "481dd45c9ae20a6140c8370ab8551d11e28a6e209ea60ecbaaf3f026e5b65722"
        const val TRAKT_CLIENT_ID = "8c0053aa008708d212e8d6651194866455110802f33c8ba82c5e7ee5f15d3a16"
    }
}
