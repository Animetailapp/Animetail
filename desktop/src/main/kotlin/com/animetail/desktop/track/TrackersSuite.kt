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
    fun isLoggedIn(): Boolean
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
        AniListTracker(),
        MyAnimeListTracker(),
        KitsuTracker(),
        ShikimoriTracker(),
        BangumiTracker(),
        KomgaTracker(),
        MangaUpdatesTracker(),
        KavitaTracker(),
        SuwayomiTracker(),
        HikkaTracker(),
        ComickTracker(),
        MangaBakaTracker(),
        SimklTracker(),
        JellyfinTracker(),
        TmdbTracker(),
        TraktTracker(),
    )

    fun trackerById(id: Long): DesktopTracker? = trackers.firstOrNull { it.id == id }

    fun loggedInTrackers(mediaType: MediaType): List<DesktopTracker> = trackers.filter { tracker ->
        val supported = if (mediaType == MediaType.ANIME) tracker.supportsAnime else tracker.supportsManga
        supported && tracker.isLoggedIn()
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
                ?: error(LocaleManager.trOrDefault("desktop_err_mu_context", "MangaUpdates response missing session context"))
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

    private fun standardStatusLabels(mediaType: MediaType): List<Pair<Long, String>> {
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

    private inner class AniListTracker : DesktopTracker {
        override val id: Long = TrackerIds.ANILIST
        override val name: String = "AniList"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.anilistToken.isNotBlank()
        override fun username(): String = settingsStore.current.anilistUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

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

    private inner class MyAnimeListTracker : DesktopTracker {
        override val id: Long = TrackerIds.MY_ANIME_LIST
        override val name: String = "MyAnimeList"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.malAccessToken.isNotBlank()
        override fun username(): String = settingsStore.current.malUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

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

    private inner class KitsuTracker : DesktopTracker {
        override val id: Long = TrackerIds.KITSU
        override val name: String = "Kitsu"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.kitsuToken.isNotBlank()
        override fun username(): String = settingsStore.current.kitsuUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            val field = if (mediaType == MediaType.ANIME) "searchAnimeByTitle" else "searchMangaByTitle"
            val countField = if (mediaType == MediaType.ANIME) "episodeCount" else "chapterCount"
            val typePath = if (mediaType == MediaType.ANIME) "anime" else "manga"
            val gql = """
                query (${'$'}title: String!) {
                  $field(title: ${'$'}title, first: 15) {
                    nodes {
                      id
                      slug
                      titles { canonical }
                      posterImage { original { url } }
                      $countField
                    }
                  }
                }
            """.trimIndent()
            val payload = JSONObject()
                .put("query", gql)
                .put("variables", JSONObject().put("title", query))
                .toString()
            val req = Request.Builder()
                .url("https://kitsu.app/api/graphql")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMime))
                .build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val nodes = JSONObject(resp.body.string())
                        .optJSONObject("data")
                        ?.optJSONObject(field)
                        ?.optJSONArray("nodes")
                        ?: return@withContext emptyList()
                    buildList {
                        for (i in 0 until nodes.length()) {
                            val n = nodes.optJSONObject(i) ?: continue
                            val remoteId = n.optString("id").toLongOrNull() ?: continue
                            val slug = n.optString("slug").ifBlank { remoteId.toString() }
                            val title = n.optJSONObject("titles")?.optString("canonical").orEmpty()
                            val cover = n.optJSONObject("posterImage")
                                ?.optJSONObject("original")
                                ?.optString("url")
                                ?.takeIf { it.isNotBlank() }
                            add(
                                TrackerSearchResult(
                                    trackerId = id,
                                    remoteId = remoteId,
                                    title = title,
                                    coverUrl = cover,
                                    totalCount = n.optLong(countField, 0L),
                                    siteUrl = "https://kitsu.app/$typePath/$slug",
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
            val token = settingsStore.current.kitsuToken
            if (token.isBlank()) return@withContext false
            val kitsuType = if (mediaType == MediaType.ANIME) "ANIME" else "MANGA"
            val kitsuStatus = when (status) {
                2L -> "COMPLETED"
                3L -> "ON_HOLD"
                4L -> "DROPPED"
                5L -> "PLANNED"
                else -> "CURRENT"
            }
            val gql = """
                mutation (${'$'}input: LibraryEntryCreateInput!) {
                  libraryEntry {
                    create(input: ${'$'}input) {
                      libraryEntry { id progress }
                    }
                  }
                }
            """.trimIndent()
            val input = JSONObject()
                .put("mediaId", remoteId.toString())
                .put("mediaType", kitsuType)
                .put("status", kitsuStatus)
                .put("progress", progress.coerceAtLeast(0))
            if (score > 0.0) {
                input.put("rating", (score * 2.0).toInt().coerceIn(2, 20))
            }
            val payload = JSONObject()
                .put("query", gql)
                .put("variables", JSONObject().put("input", input))
                .toString()
            val req = Request.Builder()
                .url("https://kitsu.app/api/graphql")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        }
    }

    private inner class ShikimoriTracker : DesktopTracker {
        override val id: Long = TrackerIds.SHIKIMORI
        override val name: String = "Shikimori"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.shikimoriToken.isNotBlank()
        override fun username(): String = settingsStore.current.shikimoriUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            val endpoint = if (mediaType == MediaType.ANIME) "animes" else "mangas"
            val countField = if (mediaType == MediaType.ANIME) "episodes" else "chapters"
            val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
            val reqBuilder = Request.Builder()
                .url("https://shikimori.one/api/$endpoint?search=$encoded&limit=15")
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "application/json")
                .get()
            settingsStore.current.shikimoriToken.takeIf { it.isNotBlank() }?.let {
                reqBuilder.header("Authorization", "Bearer $it")
            }
            runCatching {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val arr = JSONArray(resp.body.string())
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val remoteId = obj.optLong("id", 0L)
                            if (remoteId <= 0L) continue
                            val relImage = obj.optJSONObject("image")?.optString("original")
                            val coverUrl = relImage?.takeIf { it.isNotBlank() }?.let {
                                if (it.startsWith("http")) it else "https://shikimori.one$it"
                            }
                            val relUrl = obj.optString("url")
                            add(
                                TrackerSearchResult(
                                    trackerId = id,
                                    remoteId = remoteId,
                                    title = obj.optString("name"),
                                    coverUrl = coverUrl,
                                    totalCount = obj.optLong(countField, 0L),
                                    siteUrl = if (relUrl.startsWith("http")) relUrl else "https://shikimori.one$relUrl",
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
            val token = settingsStore.current.shikimoriToken
            if (token.isBlank()) return@withContext false
            val userId = fetchShikimoriUserId(token) ?: return@withContext false
            val targetType = if (mediaType == MediaType.ANIME) "Anime" else "Manga"
            val progressKey = if (mediaType == MediaType.ANIME) "episodes" else "chapters"
            val shikiStatus = when (status) {
                2L -> "completed"
                3L -> "on_hold"
                4L -> "dropped"
                5L -> "planned"
                else -> "watching"
            }
            val userRate = JSONObject()
                .put("user_id", userId)
                .put("target_id", remoteId)
                .put("target_type", targetType)
                .put("status", shikiStatus)
                .put(progressKey, progress.coerceAtLeast(0))
            if (score > 0.0) {
                userRate.put("score", score.toInt().coerceIn(0, 10))
            }
            val payload = JSONObject().put("user_rate", userRate).toString()
            val req = Request.Builder()
                .url("https://shikimori.one/api/v2/user_rates")
                .header("Authorization", "Bearer $token")
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        }

        override suspend fun removeRemote(mediaType: MediaType, remoteId: Long): Boolean = withContext(Dispatchers.IO) {
            val token = settingsStore.current.shikimoriToken
            if (token.isBlank()) return@withContext false
            val req = Request.Builder()
                .url("https://shikimori.one/api/v2/user_rates/$remoteId")
                .header("Authorization", "Bearer $token")
                .header("User-Agent", DESKTOP_USER_AGENT)
                .delete()
                .build()
            runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        }

        private fun fetchShikimoriUserId(token: String): Long? {
            val req = Request.Builder()
                .url("https://shikimori.one/api/users/whoami")
                .header("Authorization", "Bearer $token")
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()
            return runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else JSONObject(resp.body.string()).optLong("id").takeIf { it > 0L }
                }
            }.getOrNull()
        }
    }

    private inner class BangumiTracker : DesktopTracker {
        override val id: Long = TrackerIds.BANGUMI
        override val name: String = "Bangumi"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.bangumiToken.isNotBlank()
        override fun username(): String = settingsStore.current.bangumiUsername
        override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> {
            val doing = if (mediaType == MediaType.ANIME) {
                LocaleManager.trOrDefault("watching", "Watching")
            } else {
                LocaleManager.trOrDefault("reading", "Reading")
            }
            return listOf(
                3L to doing,
                2L to LocaleManager.trOrDefault("completed", "Completed"),
                4L to LocaleManager.trOrDefault("on_hold", "On hold"),
                5L to LocaleManager.trOrDefault("dropped", "Dropped"),
                1L to LocaleManager.trOrDefault(
                    if (mediaType == MediaType.ANIME) "plan_to_watch" else "plan_to_read",
                    "Plan",
                ),
            )
        }

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            val typeFilter = if (mediaType == MediaType.ANIME) 2 else 1
            val payload = JSONObject()
                .put("keyword", query.trim())
                .put("sort", "match")
                .put("filter", JSONObject().put("type", JSONArray().put(typeFilter)))
                .toString()
            val reqBuilder = Request.Builder()
                .url("https://api.bgm.tv/v0/search/subjects?limit=15")
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMime))
            settingsStore.current.bangumiToken.takeIf { it.isNotBlank() }?.let {
                reqBuilder.header("Authorization", "Bearer $it")
            }
            runCatching {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val data = JSONObject(resp.body.string()).optJSONArray("data") ?: return@withContext emptyList()
                    buildList {
                        for (i in 0 until data.length()) {
                            val obj = data.optJSONObject(i) ?: continue
                            val remoteId = obj.optLong("id", 0L)
                            if (remoteId <= 0L) continue
                            val title = obj.optString("name_cn").ifBlank { obj.optString("name") }
                            val cover = obj.optJSONObject("images")?.optString("large")
                                ?.ifBlank { obj.optJSONObject("images")?.optString("common") }
                                ?.takeIf { it.isNotBlank() }
                            val total = if (mediaType == MediaType.ANIME) {
                                obj.optLong("eps", 0L)
                            } else {
                                obj.optLong("volumes", 0L)
                            }
                            add(
                                TrackerSearchResult(
                                    trackerId = id,
                                    remoteId = remoteId,
                                    title = title,
                                    coverUrl = cover,
                                    totalCount = total,
                                    siteUrl = "https://bgm.tv/subject/$remoteId",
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
            val token = settingsStore.current.bangumiToken
            if (token.isBlank()) return@withContext false
            val bgmType = status.toInt().coerceIn(1, 5)
            val payload = JSONObject()
                .put("type", bgmType)
                .put("ep_status", progress.coerceAtLeast(0))
                .put("rate", score.toInt().coerceIn(0, 10))
                .toString()
            val req = Request.Builder()
                .url("https://api.bgm.tv/v0/users/-/collections/$remoteId")
                .header("Authorization", "Bearer $token")
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        }
    }

    private inner class MangaUpdatesTracker : DesktopTracker {
        override val id: Long = TrackerIds.MANGA_UPDATES
        override val name: String = "MangaUpdates"
        override val supportsAnime: Boolean = false
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.mangaUpdatesToken.isNotBlank()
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

    private inner class SimklTracker : DesktopTracker {
        override val id: Long = TrackerIds.SIMKL
        override val name: String = "Simkl"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = false

        override fun isLoggedIn(): Boolean = settingsStore.current.simklToken.isNotBlank()
        override fun username(): String = settingsStore.current.simklUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            if (mediaType != MediaType.ANIME) return@withContext emptyList()
            val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
            val req = Request.Builder()
                .url("https://api.simkl.com/search/anime?q=$encoded&client_id=$SIMKL_CLIENT_ID")
                .header("simkl-api-key", SIMKL_CLIENT_ID)
                .header("Accept", "application/json")
                .get()
                .build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val arr = JSONArray(resp.body.string())
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val ids = obj.optJSONObject("ids")
                            val remoteId = ids?.optLong("simkl_id", 0L)
                                ?.takeIf { it > 0L }
                                ?: ids?.optLong("simkl", 0L)
                                ?: 0L
                            if (remoteId <= 0L) continue
                            val poster = obj.optString("poster").takeIf { it.isNotBlank() }
                            val slug = ids?.optString("slug").orEmpty()
                            add(
                                TrackerSearchResult(
                                    trackerId = id,
                                    remoteId = remoteId,
                                    title = obj.optString("title"),
                                    coverUrl = poster?.let { "https://simkl.in/posters/${it}_m.jpg" },
                                    totalCount = obj.optLong("ep_count", 0L),
                                    siteUrl = if (slug.isNotBlank()) {
                                        "https://simkl.com/anime/$remoteId/$slug"
                                    } else {
                                        "https://simkl.com/anime/$remoteId"
                                    },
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
            val token = settingsStore.current.simklToken
            if (token.isBlank() || mediaType != MediaType.ANIME) return@withContext false
            val simklStatus = when (status) {
                2L -> "completed"
                3L -> "hold"
                4L -> "dropped"
                5L -> "plantowatch"
                else -> "watching"
            }
            val listPayload = JSONObject().put(
                "shows",
                JSONArray().put(
                    JSONObject()
                        .put("ids", JSONObject().put("simkl", remoteId))
                        .put("to", simklStatus),
                ),
            ).toString()
            val listReq = Request.Builder()
                .url("https://api.simkl.com/sync/add-to-list")
                .header("Authorization", "Bearer $token")
                .header("simkl-api-key", SIMKL_CLIENT_ID)
                .header("Accept", "application/json")
                .post(listPayload.toRequestBody(jsonMime))
                .build()
            val listOk = runCatching { client.newCall(listReq).execute().use { it.isSuccessful } }.getOrDefault(false)
            if (progress > 0) {
                val episodes = JSONArray()
                for (ep in 1..progress) {
                    episodes.put(JSONObject().put("number", ep))
                }
                val histPayload = JSONObject().put(
                    "shows",
                    JSONArray().put(
                        JSONObject()
                            .put("ids", JSONObject().put("simkl", remoteId))
                            .put("episodes", episodes),
                    ),
                ).toString()
                val histReq = Request.Builder()
                    .url("https://api.simkl.com/sync/history")
                    .header("Authorization", "Bearer $token")
                    .header("simkl-api-key", SIMKL_CLIENT_ID)
                    .header("Accept", "application/json")
                    .post(histPayload.toRequestBody(jsonMime))
                    .build()
                runCatching { client.newCall(histReq).execute().close() }
            }
            if (score > 0.0) {
                val ratingPayload = JSONObject().put(
                    "shows",
                    JSONArray().put(
                        JSONObject()
                            .put("ids", JSONObject().put("simkl", remoteId))
                            .put("rating", score.toInt().coerceIn(1, 10)),
                    ),
                ).toString()
                val ratingReq = Request.Builder()
                    .url("https://api.simkl.com/sync/ratings")
                    .header("Authorization", "Bearer $token")
                    .header("simkl-api-key", SIMKL_CLIENT_ID)
                    .post(ratingPayload.toRequestBody(jsonMime))
                    .build()
                runCatching { client.newCall(ratingReq).execute().close() }
            }
            listOk
        }
    }

    private inner class TraktTracker : DesktopTracker {
        override val id: Long = TrackerIds.TRAKT
        override val name: String = "Trakt"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = false

        override fun isLoggedIn(): Boolean = settingsStore.current.traktToken.isNotBlank()
        override fun username(): String = settingsStore.current.traktUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            if (mediaType != MediaType.ANIME) return@withContext emptyList()
            val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
            val req = Request.Builder()
                .url("https://api.trakt.tv/search/show,movie?extended=full,images&limit=15&query=$encoded")
                .header("Accept", "application/json")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", TRAKT_CLIENT_ID)
                .header("User-Agent", DESKTOP_USER_AGENT)
                .get()
                .build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val arr = JSONArray(resp.body.string())
                    buildList {
                        for (i in 0 until arr.length()) {
                            val row = arr.optJSONObject(i) ?: continue
                            val type = row.optString("type")
                            val obj = row.optJSONObject(type) ?: continue
                            val ids = obj.optJSONObject("ids") ?: continue
                            val remoteId = ids.optLong("trakt", 0L)
                            if (remoteId <= 0L) continue
                            val slug = ids.optString("slug").ifBlank { remoteId.toString() }
                            val pathType = if (type == "movie") "movies" else "shows"
                            val posterRaw = obj.optJSONObject("images")
                                ?.optJSONArray("poster")
                                ?.optString(0)
                                ?.takeIf { it.isNotBlank() }
                            val coverUrl = posterRaw?.let { if (it.startsWith("http")) it else "https://$it" }
                            add(
                                TrackerSearchResult(
                                    trackerId = id,
                                    remoteId = remoteId,
                                    title = obj.optString("title"),
                                    coverUrl = coverUrl,
                                    totalCount = obj.optLong("aired_episodes", 0L),
                                    siteUrl = "https://trakt.tv/$pathType/$slug",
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
            val token = settingsStore.current.traktToken
            if (token.isBlank() || mediaType != MediaType.ANIME) return@withContext false
            val showObj = JSONObject().put("ids", JSONObject().put("trakt", remoteId))
            if (progress > 0) {
                val epArr = JSONArray()
                for (ep in 1..progress) {
                    epArr.put(JSONObject().put("number", ep))
                }
                showObj.put("seasons", JSONArray().put(JSONObject().put("number", 1).put("episodes", epArr)))
            }
            val payload = JSONObject().put("shows", JSONArray().put(showObj)).toString()
            val req = Request.Builder()
                .url("https://api.trakt.tv/sync/history")
                .header("Authorization", "Bearer $token")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", TRAKT_CLIENT_ID)
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMime))
                .build()
            val ok = runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
            if (score > 0.0) {
                val ratingPayload = JSONObject().put(
                    "shows",
                    JSONArray().put(
                        JSONObject()
                            .put("ids", JSONObject().put("trakt", remoteId))
                            .put("rating", score.toInt().coerceIn(1, 10)),
                    ),
                ).toString()
                val ratingReq = Request.Builder()
                    .url("https://api.trakt.tv/sync/ratings")
                    .header("Authorization", "Bearer $token")
                    .header("trakt-api-version", "2")
                    .header("trakt-api-key", TRAKT_CLIENT_ID)
                    .header("User-Agent", DESKTOP_USER_AGENT)
                    .post(ratingPayload.toRequestBody(jsonMime))
                    .build()
                runCatching { client.newCall(ratingReq).execute().close() }
            }
            ok
        }
    }

    private inner class HikkaTracker : DesktopTracker {
        override val id: Long = TrackerIds.HIKKA
        override val name: String = "Hikka"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.hikkaToken.isNotBlank()
        override fun username(): String = settingsStore.current.hikkaUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            val typePath = if (mediaType == MediaType.ANIME) "anime" else "manga"
            val payload = JSONObject()
                .put("query", query.trim())
                .put("only_translated", false)
                .put("score", JSONArray().put(0).put(10))
                .put("sort", JSONArray().put("score:desc").put("scored_by:desc"))
                .toString()
            val reqBuilder = Request.Builder()
                .url("https://api.hikka.io/$typePath?page=1&size=20")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMime))
            settingsStore.current.hikkaToken.takeIf { it.isNotBlank() }?.let {
                reqBuilder.header("auth", it)
            }
            runCatching {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val list = JSONObject(resp.body.string()).optJSONArray("list") ?: return@withContext emptyList()
                    buildList {
                        for (i in 0 until list.length()) {
                            val obj = list.optJSONObject(i) ?: continue
                            val slug = obj.optString("slug").ifBlank { continue }
                            val remoteId = obj.optLong("mal_id", 0L).takeIf { it > 0L }
                                ?: slug.hashCode().toLong().and(0x7fffffffL)
                            val title = obj.optString("title_ua")
                                .ifBlank { obj.optString("title_en") }
                                .ifBlank { obj.optString("title_ja") }
                            val total = if (mediaType == MediaType.ANIME) {
                                obj.optLong("episodes_total", 0L)
                            } else {
                                obj.optLong("chapters", 0L)
                            }
                            add(
                                TrackerSearchResult(
                                    trackerId = id,
                                    remoteId = remoteId,
                                    title = title,
                                    coverUrl = obj.optString("image").takeIf { it.isNotBlank() },
                                    totalCount = total,
                                    siteUrl = "https://hikka.io/$typePath/$slug",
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
            val token = settingsStore.current.hikkaToken
            if (token.isBlank()) return@withContext false
            val typePath = if (mediaType == MediaType.ANIME) "anime" else "manga"
            val hikkaStatus = when (status) {
                2L -> "completed"
                3L -> "on_hold"
                4L -> "dropped"
                5L -> "planned"
                else -> if (mediaType == MediaType.ANIME) "watching" else "reading"
            }
            val progressKey = if (mediaType == MediaType.ANIME) "episodes" else "chapters"
            val payload = JSONObject()
                .put("status", hikkaStatus)
                .put(progressKey, progress.coerceAtLeast(0))
                .apply { if (score > 0.0) put("score", score.toInt().coerceIn(1, 10)) }
                .toString()
            val req = Request.Builder()
                .url("https://api.hikka.io/read/$typePath/$remoteId")
                .header("auth", token)
                .header("Accept", "application/json")
                .put(payload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        }
    }

    private inner class TmdbTracker : DesktopTracker {
        override val id: Long = TrackerIds.TMDB
        override val name: String = "TMDB"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = false

        override fun isLoggedIn(): Boolean = settingsStore.current.tmdbApiKey.isNotBlank()
        override fun username(): String = settingsStore.current.tmdbUsername.ifBlank {
            if (isLoggedIn()) "API Key" else ""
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

    private inner class ComickTracker : DesktopTracker {
        override val id: Long = TrackerIds.COMICK
        override val name: String = "Comick"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.comickToken.isNotBlank()
        override fun username(): String = settingsStore.current.comickUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            val typeParam = if (mediaType == MediaType.ANIME) "anime" else "manga"
            val encoded = URLEncoder.encode(query.trim().take(100), Charsets.UTF_8)
            val reqBuilder = Request.Builder()
                .url("https://api.comick.dev/integrations/v1/titles?q=$encoded&media_type=$typeParam&limit=20")
                .header("User-Agent", DESKTOP_USER_AGENT)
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
                .header("User-Agent", DESKTOP_USER_AGENT)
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
                .header("User-Agent", DESKTOP_USER_AGENT)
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
                .header("User-Agent", DESKTOP_USER_AGENT)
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

    private inner class MangaBakaTracker : DesktopTracker {
        override val id: Long = TrackerIds.MANGA_BAKA
        override val name: String = "MangaBaka"
        override val supportsAnime: Boolean = false
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.mangaBakaToken.isNotBlank()
        override fun username(): String = settingsStore.current.mangaBakaUsername
        override fun statusLabels(mediaType: MediaType) = standardStatusLabels(mediaType)

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            if (mediaType != MediaType.MANGA) return@withContext emptyList()
            val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8)
            val req = Request.Builder()
                .url("https://api.mangabaka.org/v1/series/search?q=$encoded&type_not=novel")
                .header("User-Agent", DESKTOP_USER_AGENT)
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
                .header("User-Agent", DESKTOP_USER_AGENT)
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
                .header("User-Agent", DESKTOP_USER_AGENT)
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
                .header("User-Agent", DESKTOP_USER_AGENT)
                .delete()
                .build()
            runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        }
    }

    private inner class KomgaTracker : DesktopTracker {
        override val id: Long = TrackerIds.KOMGA
        override val name: String = "Komga"
        override val supportsAnime: Boolean = false
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.komgaUrl.isNotBlank()
        override fun username(): String = settingsStore.current.komgaUsername.ifBlank {
            if (isLoggedIn()) "Komga" else ""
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
            header("User-Agent", DESKTOP_USER_AGENT)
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

    private inner class KavitaTracker : DesktopTracker {
        override val id: Long = TrackerIds.KAVITA
        override val name: String = "Kavita"
        override val supportsAnime: Boolean = false
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean =
            settingsStore.current.kavitaUrl.isNotBlank() && settingsStore.current.kavitaApiKey.isNotBlank()

        override fun username(): String = settingsStore.current.kavitaUsername.ifBlank {
            if (isLoggedIn()) "Kavita" else ""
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

    private inner class SuwayomiTracker : DesktopTracker {
        override val id: Long = TrackerIds.SUWAYOMI
        override val name: String = "Suwayomi"
        override val supportsAnime: Boolean = false
        override val supportsManga: Boolean = true

        override fun isLoggedIn(): Boolean = settingsStore.current.suwayomiUrl.isNotBlank()
        override fun username(): String = settingsStore.current.suwayomiUsername.ifBlank {
            if (isLoggedIn()) "Suwayomi" else ""
        }

        override fun statusLabels(mediaType: MediaType): List<Pair<Long, String>> = listOf(
            1L to LocaleManager.trOrDefault("reading", "Reading"),
            2L to LocaleManager.trOrDefault("completed", "Completed"),
            5L to LocaleManager.trOrDefault("desktop_track_unread", "Unread"),
        )

        private fun Request.Builder.applySuwayomiAuth(): Request.Builder = apply {
            val user = settingsStore.current.suwayomiUsername.trim()
            val pass = settingsStore.current.suwayomiPassword
            if (user.isNotBlank()) {
                header("Authorization", Credentials.basic(user, pass))
            }
            header("Accept", "application/json")
        }

        override suspend fun search(mediaType: MediaType, query: String): List<TrackerSearchResult> = withContext(
            Dispatchers.IO,
        ) {
            val baseUrl = settingsStore.current.suwayomiUrl.trim().trimEnd('/')
            if (mediaType != MediaType.MANGA || baseUrl.isBlank()) return@withContext emptyList()
            val gql = """
                query (${'$'}title: String!) {
                  mangas(
                    condition: { inLibrary: true }
                    filter: { title: { includesInsensitive: ${'$'}title } }
                    first: 20
                  ) {
                    nodes {
                      id
                      title
                      thumbnailUrl
                      chapters { totalCount }
                    }
                  }
                }
            """.trimIndent()
            val payload = JSONObject()
                .put("query", gql)
                .put("variables", JSONObject().put("title", query.trim()))
                .toString()
            val req = Request.Builder()
                .url("$baseUrl/api/graphql")
                .applySuwayomiAuth()
                .post(payload.toRequestBody(jsonMime))
                .build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val nodes = JSONObject(resp.body.string())
                        .optJSONObject("data")
                        ?.optJSONObject("mangas")
                        ?.optJSONArray("nodes")
                        ?: return@withContext emptyList()
                    buildList {
                        for (i in 0 until nodes.length()) {
                            val n = nodes.optJSONObject(i) ?: continue
                            val remoteId = n.optLong("id", 0L)
                            if (remoteId <= 0L) continue
                            val thumb = n.optString("thumbnailUrl").takeIf { it.isNotBlank() }?.let {
                                if (it.startsWith("http")) it else "$baseUrl$it"
                            }
                            add(
                                TrackerSearchResult(
                                    trackerId = id,
                                    remoteId = remoteId,
                                    title = n.optString("title"),
                                    coverUrl = thumb,
                                    totalCount = n.optJSONObject("chapters")?.optLong("totalCount", 0L) ?: 0L,
                                    siteUrl = "$baseUrl/manga/$remoteId",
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
            val baseUrl = settingsStore.current.suwayomiUrl.trim().trimEnd('/')
            if (mediaType != MediaType.MANGA || baseUrl.isBlank()) return@withContext false
            val chaptersQuery = """
                query (${'$'}mangaId: Int!, ${'$'}chapterNum: Float!) {
                  chapters(
                    condition: { mangaId: ${'$'}mangaId, isRead: false }
                    filter: { chapterNumber: { lessThanOrEqualTo: ${'$'}chapterNum } }
                  ) {
                    nodes { id }
                  }
                }
            """.trimIndent()
            val queryPayload = JSONObject()
                .put("query", chaptersQuery)
                .put(
                    "variables",
                    JSONObject()
                        .put("mangaId", remoteId.toInt())
                        .put("chapterNum", progress.toDouble()),
                )
                .toString()
            val queryReq = Request.Builder()
                .url("$baseUrl/api/graphql")
                .applySuwayomiAuth()
                .post(queryPayload.toRequestBody(jsonMime))
                .build()
            val chapterIds = runCatching {
                client.newCall(queryReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext false
                    val nodes = JSONObject(resp.body.string())
                        .optJSONObject("data")
                        ?.optJSONObject("chapters")
                        ?.optJSONArray("nodes")
                        ?: return@withContext true
                    buildList {
                        for (i in 0 until nodes.length()) {
                            val cid = nodes.optJSONObject(i)?.optInt("id", 0) ?: 0
                            if (cid > 0) add(cid)
                        }
                    }
                }
            }.getOrNull() ?: return@withContext false
            if (chapterIds.isEmpty()) return@withContext true

            val mutation = """
                mutation (${'$'}ids: [Int!]!) {
                  updateChapters(input: { ids: ${'$'}ids, patch: { isRead: true } }) {
                    chapters { id }
                  }
                }
            """.trimIndent()
            val idsArr = JSONArray().apply { chapterIds.forEach { put(it) } }
            val mutPayload = JSONObject()
                .put("query", mutation)
                .put("variables", JSONObject().put("ids", idsArr))
                .toString()
            val mutReq = Request.Builder()
                .url("$baseUrl/api/graphql")
                .applySuwayomiAuth()
                .post(mutPayload.toRequestBody(jsonMime))
                .build()
            runCatching { client.newCall(mutReq).execute().use { it.isSuccessful } }.getOrDefault(false)
        }
    }

    private inner class JellyfinTracker : DesktopTracker {
        override val id: Long = TrackerIds.JELLYFIN
        override val name: String = "Jellyfin"
        override val supportsAnime: Boolean = true
        override val supportsManga: Boolean = false

        override fun isLoggedIn(): Boolean =
            settingsStore.current.jellyfinUrl.isNotBlank() && settingsStore.current.jellyfinApiKey.isNotBlank()

        override fun username(): String = settingsStore.current.jellyfinUsername.ifBlank {
            if (isLoggedIn()) "Jellyfin" else ""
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

    companion object {
        private const val DESKTOP_USER_AGENT = "Animetail-Desktop/0.21.2"
        private const val KITSU_CLIENT_ID = "dd031b32d2f56c990b1425efe6c42ad847e7fe3ab46bf1299f05ecd856bdb7dd"
        private const val KITSU_CLIENT_SECRET = "54d7307928f63414defd96399fc31ba847961ceaecef3a5fd93144e960c0e151"
        private const val SIMKL_CLIENT_ID = "481dd45c9ae20a6140c8370ab8551d11e28a6e209ea60ecbaaf3f026e5b65722"
        private const val TRAKT_CLIENT_ID = "8c0053aa008708d212e8d6651194866455110802f33c8ba82c5e7ee5f15d3a16"
    }
}
