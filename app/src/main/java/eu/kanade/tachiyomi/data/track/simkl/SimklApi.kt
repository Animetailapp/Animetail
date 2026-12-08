package eu.kanade.tachiyomi.data.track.simkl

import android.net.Uri
import androidx.core.net.toUri
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklAnimeResponse
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklOAuth
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklSearchResult
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklSyncResult
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklSyncWatched
import eu.kanade.tachiyomi.data.track.simkl.dto.SimklUser
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.jsonMime
import eu.kanade.tachiyomi.network.parseAs
import eu.kanade.tachiyomi.util.PkceUtil
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.FormBody
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack

class SimklApi internal constructor(
    private val client: OkHttpClient,
    interceptor: SimklInterceptor,
    private val json: Json,
    private val apiUrl: String,
) {
    constructor(
        client: OkHttpClient,
        interceptor: SimklInterceptor,
        json: Json,
    ) : this(client, interceptor, json, API_URL)

    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    suspend fun addLibAnime(track: AnimeTrack): AnimeTrack {
        return withIOContext {
            val type = track.tracking_url
                .substringAfter("/")
                .substringBefore("/")
            val mediaType = if (type == "movies") "movies" else "shows"
            addToList(track, mediaType)

            track
        }
    }

    private suspend fun addToList(track: AnimeTrack, mediaType: String) {
        val payload = buildJsonObject {
            putJsonArray(mediaType) {
                addJsonObject {
                    putJsonObject("ids") {
                        put("simkl", track.remote_id)
                    }
                    put("to", track.toSimklStatus())
                }
            }
        }.toString().toRequestBody(jsonMime)
        authClient.newCall(
            POST("$apiUrl/sync/add-to-list", body = payload),
        ).awaitSuccess()
    }

    private suspend fun updateRating(track: AnimeTrack, mediaType: String) {
        val payload = buildJsonObject {
            putJsonArray(mediaType) {
                addJsonObject {
                    putJsonObject("ids") {
                        put("simkl", track.remote_id)
                    }
                    put("rating", track.score.toInt())
                }
            }
        }.toString().toRequestBody(jsonMime)

        if (track.score == 0.0) {
            authClient.newCall(
                POST("$apiUrl/sync/ratings/remove", body = payload),
            ).awaitSuccess()
        } else {
            authClient.newCall(
                POST("$apiUrl/sync/ratings", body = payload),
            ).awaitSuccess()
        }
    }

    private suspend fun updateProgress(track: AnimeTrack, currentSeen: Int) {
        val update = computeProgressUpdate(
            currentSeen = currentSeen,
            targetSeen = track.last_episode_seen.toInt(),
        ) ?: return
        val endpoint = when (update) {
            is ProgressUpdate.Add -> "$apiUrl/sync/history"
            is ProgressUpdate.Remove -> "$apiUrl/sync/history/remove"
        }
        val body = buildProgressJson(track.remote_id, update.episodes).toRequestBody(jsonMime)
        authClient.newCall(POST(endpoint, body = body)).awaitSuccess()
    }

    suspend fun updateLibAnime(track: AnimeTrack): AnimeTrack {
        return withIOContext {
            // determine media type
            val type = track.tracking_url
                .substringAfter("/")
                .substringBefore("/")
            val mediaType = if (type == "movies") "movies" else "shows"
            // update progress only for shows
            if (type != "movies") {
                val currentSeen = findLibAnime(track)?.last_episode_seen?.toInt() ?: 0
                updateProgress(track, currentSeen)
            }
            // add to correct list
            addToList(track, mediaType)
            // update rating
            updateRating(track, mediaType)

            track
        }
    }

    suspend fun searchAnime(search: String, type: String): List<AnimeTrackSearch> {
        return withIOContext {
            val searchUrl = "$apiUrl/search/$type".toHttpUrl().newBuilder()
                .addQueryParameter("q", search)
                .addQueryParameter("extended", "full")
                .addQueryParameter("client_id", CLIENT_ID)
                .build()
            with(json) {
                authClient.newCall(GET(searchUrl.toString()))
                    .awaitSuccess()
                    .parseAs<List<SimklSearchResult>>()
                    .map { it.toTrackSearch(type) }
            }
        }
    }

    suspend fun getAnimeDetails(id: Long): AnimeTrackSearch? {
        return withIOContext {
            val searchUrl = "$apiUrl/search/id".toHttpUrl().newBuilder()
                .addQueryParameter("simkl", id.toString())
                .addQueryParameter("extended", "full")
                .addQueryParameter("client_id", CLIENT_ID)
                .build()
            with(json) {
                try {
                    authClient.newCall(GET(searchUrl.toString()))
                        .awaitSuccess()
                        .parseAs<List<SimklSearchResult>>()
                        .firstOrNull()
                        ?.toTrackSearch("anime")
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    /**
     * Checks if the given [track] exists in the user's list and
     * returns all info about it or null if it isn't found.
     */
    suspend fun findLibAnime(track: AnimeTrack): AnimeTrack? {
        return withIOContext {
            val payload = buildJsonArray {
                addJsonObject {
                    put("simkl", track.remote_id)
                }
            }.toString().toRequestBody(jsonMime)
            val foundAnime = with(json) {
                authClient.newCall(
                    POST("$apiUrl/sync/watched", body = payload),
                )
                    .awaitSuccess()
                    .parseAs<List<SimklSyncWatched>>()
                    .firstOrNull() ?: return@withIOContext null
            }

            if (foundAnime.result != true) return@withIOContext null
            val lastWatched = foundAnime.lastWatched ?: return@withIOContext null
            val status = foundAnime.list ?: return@withIOContext null
            val type = track.tracking_url
                .substringAfter("/")
                .substringBefore("/")
            val queryType = if (type == "tv") "shows" else type
            val url = "$apiUrl/sync/all-items/$queryType/$status".toHttpUrl().newBuilder()
                .addQueryParameter("date_from", lastWatched)
                .build()

            val typeName = if (type == "movies") "movie" else "show"
            val listAnime = with(json) {
                authClient.newCall(GET(url.toString()))
                    .awaitSuccess()
                    .parseAs<SimklSyncResult>()
                    .getFromType(queryType)
                    ?.firstOrNull { item ->
                        item.getFromType(typeName).ids.simkl == track.remote_id
                    } ?: return@withIOContext null
            }

            listAnime.toAnimeTrack(typeName, type, status)
        }
    }
    fun getCurrentUser(): Int {
        return runBlocking {
            with(json) {
                authClient.newCall(GET("$apiUrl/users/settings"))
                    .awaitSuccess()
                    .parseAs<SimklUser>()
                    .account.id
            }
        }
    }
    suspend fun getSimklAnimeMetadata(track: DomainAnimeTrack): TrackAnimeMetadata {
        return withIOContext {
            val type = track.remoteUrl
                .substringAfter("/")
                .substringBefore("/")
            val url = "$apiUrl/$type/${track.remoteId}?extended=full&client_id=$CLIENT_ID"

            with(json) {
                authClient.newCall(GET(url))
                    .awaitSuccess()
                    .parseAs<SimklAnimeResponse>()
                    .let {
                        TrackAnimeMetadata(
                            remoteId = it.id,
                            title = it.title,
                            thumbnailUrl = it.poster,
                            description = it.overview,
                            authors = if (type == "movies") it.director else it.network,
                            artists = it.network,
                        )
                    }
            }
        }
    }

    suspend fun accessToken(code: String): SimklOAuth {
        return withIOContext {
            try {
                with(json) {
                    client.newCall(accessTokenRequest(code))
                        .awaitSuccess()
                        .parseAs()
                }
            } finally {
                codeVerifier = ""
                oauthState = ""
            }
        }
    }

    companion object {
        const val CLIENT_ID = "481dd45c9ae20a6140c8370ab8551d11e28a6e209ea60ecbaaf3f026e5b65722"

        private const val BASE_URL = "https://simkl.com"
        private const val API_URL = "https://api.simkl.com"
        private const val OAUTH_URL = "$API_URL/oauth2/token"
        private const val LOGIN_URL = "$BASE_URL/oauth2/authorize"
        private const val SCOPES = "media:read media:write"
        const val POSTERS_URL = "https://simkl.in/posters/"

        private const val REDIRECT_URL = "animetail://simkl-auth"
        const val APP_NAME = "animetail"
        val APP_VERSION: String = BuildConfig.VERSION_NAME
        val USER_AGENT = "Animetail/${BuildConfig.VERSION_NAME}"

        @Volatile
        private var codeVerifier: String = ""

        @Volatile
        private var oauthState: String = ""

        fun authUrl(): Uri {
            val pkce = PkceUtil.generateS256Codes()
            val state = PkceUtil.generateCodeVerifier()
            codeVerifier = pkce.codeVerifier
            oauthState = state

            return LOGIN_URL.toUri().buildUpon()
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("client_id", CLIENT_ID)
                .appendQueryParameter("redirect_uri", REDIRECT_URL)
                .appendQueryParameter("scope", SCOPES)
                .appendQueryParameter("state", state)
                .appendQueryParameter("code_challenge", pkce.codeChallenge)
                .appendQueryParameter("code_challenge_method", "S256")
                .build()
        }

        fun verifyOAuthState(state: String): Boolean = oauthState.isNotEmpty() && state == oauthState

        internal fun accessTokenRequest(code: String, verifier: String = codeVerifier) = POST(
            OAUTH_URL,
            headers = Headers.Builder()
                .add("User-Agent", USER_AGENT)
                .build(),
            body = FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("client_id", CLIENT_ID)
                .add("code", code)
                .add("redirect_uri", REDIRECT_URL)
                .add("code_verifier", verifier)
                .build(),
        )

        fun refreshTokenRequest(refreshToken: String) = POST(
            OAUTH_URL,
            headers = Headers.Builder()
                .add("User-Agent", USER_AGENT)
                .build(),
            body = FormBody.Builder()
                .add("grant_type", "refresh_token")
                .add("client_id", CLIENT_ID)
                .add("refresh_token", refreshToken)
                .build(),
        )
    }
}

internal sealed interface ProgressUpdate {
    val episodes: IntRange

    data class Add(override val episodes: IntRange) : ProgressUpdate
    data class Remove(override val episodes: IntRange) : ProgressUpdate
}

internal fun computeProgressUpdate(currentSeen: Int, targetSeen: Int): ProgressUpdate? {
    val current = currentSeen.coerceAtLeast(0)
    val target = targetSeen.coerceAtLeast(0)
    return when {
        target > current -> ProgressUpdate.Add((current + 1)..target)
        target < current -> ProgressUpdate.Remove((target + 1)..current)
        else -> null
    }
}

internal fun buildProgressJson(remoteId: Long, episodes: IntRange): String = buildJsonObject {
    putJsonArray("shows") {
        addJsonObject {
            putJsonObject("ids") {
                put("simkl", remoteId)
            }
            putJsonArray("seasons") {
                addJsonObject {
                    put("number", 1)
                    putJsonArray("episodes") {
                        for (epNum in episodes) {
                            addJsonObject {
                                put("number", epNum)
                            }
                        }
                    }
                }
            }
        }
    }
}.toString()
