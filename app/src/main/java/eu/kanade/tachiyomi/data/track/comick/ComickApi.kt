package eu.kanade.tachiyomi.data.track.comick

import android.net.Uri
import androidx.core.net.toUri
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.track.comick.dto.ComickLibraryEntry
import eu.kanade.tachiyomi.data.track.comick.dto.ComickOAuth
import eu.kanade.tachiyomi.data.track.comick.dto.ComickSearchItem
import eu.kanade.tachiyomi.data.track.comick.dto.ComickSearchResult
import eu.kanade.tachiyomi.data.track.comick.dto.ComickTitleLookupResult
import eu.kanade.tachiyomi.data.track.comick.dto.ComickUser
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import eu.kanade.tachiyomi.network.DELETE
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.PUT
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.interceptor.rateLimit
import eu.kanade.tachiyomi.network.jsonMime
import eu.kanade.tachiyomi.network.parseAs
import eu.kanade.tachiyomi.util.PkceUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.FormBody
import okhttp3.Headers.Companion.headersOf
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.math.RoundingMode
import java.security.SecureRandom
import java.util.Base64
import kotlin.time.Duration.Companion.minutes
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack as Track
import eu.kanade.tachiyomi.data.track.model.MangaTrackSearch as TrackSearch
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainTrack

class ComickApi(
    private val trackerId: Long,
    baseClient: OkHttpClient,
    interceptor: ComickInterceptor,
    private val json: Json,
) {

    private val client = baseClient.newBuilder()
        .rateLimit(permits = 55, period = 1.minutes)
        .addInterceptor {
            it.request().newBuilder()
                .header("User-Agent", userAgent())
                .header("Accept", jsonMime.toString())
                .build()
                .let(it::proceed)
        }.build()

    private val authClient = client.newBuilder()
        .addInterceptor(interceptor)
        .build()

    suspend fun addLibManga(track: Track): Track {
        addLibraryEntry(
            remoteId = track.remote_id,
            status = track.status,
            progress = track.last_chapter_read,
        )
        return track
    }

    suspend fun addLibAnime(track: AnimeTrack): AnimeTrack {
        addLibraryEntry(
            remoteId = track.remote_id,
            status = track.status,
            progress = track.last_episode_seen,
        )
        return track
    }

    suspend fun deleteLibManga(track: DomainTrack) {
        deleteLibraryEntry(track.remoteId)
    }

    suspend fun deleteLibAnime(track: DomainAnimeTrack) {
        deleteLibraryEntry(track.remoteId)
    }

    suspend fun findLibManga(track: Track): Track? {
        return findLibraryEntry(track.remote_id)?.toTrack(trackerId)
    }

    suspend fun findLibAnime(track: AnimeTrack): AnimeTrack? {
        return findLibraryEntry(track.remote_id)?.toAnimeTrack(trackerId)
    }

    suspend fun updateLibManga(track: Track, clearProgress: Boolean = false): Track {
        updateLibraryEntry(
            remoteId = track.remote_id,
            status = track.status,
            score = track.score,
            progress = track.last_chapter_read,
            clearProgress = clearProgress,
        )
        return track
    }

    suspend fun updateLibAnime(track: AnimeTrack, clearProgress: Boolean = false): AnimeTrack {
        updateLibraryEntry(
            remoteId = track.remote_id,
            status = track.status,
            score = track.score,
            progress = track.last_episode_seen,
            clearProgress = clearProgress,
        )
        return track
    }

    suspend fun search(search: String): List<TrackSearch> {
        return searchTitles(search, MEDIA_TYPE_MANGA)
            .map { it.toTrackSearch(trackerId) }
    }

    suspend fun searchAnime(search: String): List<AnimeTrackSearch> {
        return searchTitles(search, MEDIA_TYPE_ANIME)
            .map { it.toAnimeTrackSearch(trackerId) }
    }

    suspend fun getMangaDetails(hid: String): TrackSearch? {
        return getTitleDetails(hid, MEDIA_TYPE_MANGA)
            ?.toTrackSearch(trackerId)
    }

    suspend fun getAnimeDetails(hid: String): AnimeTrackSearch? {
        return getTitleDetails(hid, MEDIA_TYPE_ANIME)
            ?.toAnimeTrackSearch(trackerId)
    }

    private suspend fun addLibraryEntry(
        remoteId: Long,
        status: Long,
        progress: Double,
    ) {
        withContext(Dispatchers.IO) {
            val url = libraryUrl(remoteId)
            val body = buildJsonObject {
                put("status", status.toApiListStatus())
                if (progress > 0) {
                    putJsonObject("progress") {
                        put("number", formatProgress(progress))
                    }
                } else {
                    put("progress", null)
                }
            }
                .toString()
                .toRequestBody(jsonMime)

            authClient
                .newCall(PUT(url, body = body))
                .awaitSuccess()
                .close()
        }
    }

    private suspend fun updateLibraryEntry(
        remoteId: Long,
        status: Long,
        score: Double,
        progress: Double,
        clearProgress: Boolean = false,
    ) {
        withContext(Dispatchers.IO) {
            val url = libraryUrl(remoteId)
            val body = buildJsonObject {
                // Comick writes accept integer 1..10 or null; omit fractional imported ratings to preserve them.
                if (score == 0.0) {
                    put("rating", null)
                } else if (score > 0.0 && score % 1.0 == 0.0) {
                    put("rating", score.toInt())
                }
                put("status", status.toApiListStatus())
                // Only clear progress on deliberate resets so unrepresentable remote values (e.g. "SP1") are preserved.
                if (progress > 0) {
                    putJsonObject("progress") {
                        put("number", formatProgress(progress))
                    }
                } else if (clearProgress) {
                    put("progress", null)
                }
            }
                .toString()
                .toRequestBody(jsonMime)

            val request = Request.Builder()
                .url(url)
                .patch(body)
                .build()

            authClient.newCall(request)
                .awaitSuccess()
                .close()
        }
    }

    private suspend fun deleteLibraryEntry(remoteId: Long) {
        withContext(Dispatchers.IO) {
            val url = libraryUrl(remoteId)
            authClient
                .newCall(DELETE(url, body = RequestBody.EMPTY))
                .awaitSuccess()
                .close()
        }
    }

    private suspend fun findLibraryEntry(remoteId: Long): ComickLibraryEntry? {
        return withContext(Dispatchers.IO) {
            val url = libraryUrl(remoteId)
            with(json) {
                try {
                    authClient.newCall(GET(url))
                        .awaitSuccess()
                        .parseAs<ComickLibraryEntry>()
                } catch (e: HttpException) {
                    if (e.code == 404) {
                        return@with null
                    }
                    throw e
                }
            }
        }
    }

    private suspend fun searchTitles(search: String, mediaType: String): List<ComickSearchItem> {
        return withContext(Dispatchers.IO) {
            val url = "$RESOURCE_URL/titles".toHttpUrl().newBuilder()
                // Comick throws a 400 when the query is over 100 characters
                .addQueryParameter("q", search.take(100))
                .addQueryParameter("media_type", mediaType)
                .addQueryParameter("limit", "20")
                .build()
                .toString()

            with(json) {
                authClient.newCall(GET(url))
                    .awaitSuccess()
                    .parseAs<ComickSearchResult>()
                    .data
            }
        }
    }

    private suspend fun getTitleDetails(hid: String, expectedMediaType: String): ComickSearchItem? {
        return withContext(Dispatchers.IO) {
            val url = titleUrl(hid)
            with(json) {
                try {
                    val item = authClient.newCall(GET(url))
                        .awaitSuccess()
                        .parseAs<ComickTitleLookupResult>()
                        .data
                    item.takeIf { it.mediaType == null || it.mediaType == expectedMediaType }
                } catch (e: HttpException) {
                    if (e.code == 404) {
                        return@with null
                    }
                    throw e
                }
            }
        }
    }

    private fun libraryUrl(remoteId: Long): String = "$RESOURCE_URL/me/library".toHttpUrl().newBuilder()
        .addPathSegment(remoteId.toHid())
        .build()
        .toString()

    private fun titleUrl(hid: String): String = "$RESOURCE_URL/titles".toHttpUrl().newBuilder()
        .addPathSegment(hid)
        .build()
        .toString()

    private fun formatProgress(value: Double): String = value.toBigDecimal()
        .setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()

    suspend fun getCurrentUser(): ComickUser {
        return withContext(Dispatchers.IO) {
            val url = "$RESOURCE_URL/me"

            with(json) {
                authClient.newCall(GET(url))
                    .awaitSuccess()
                    .parseAs<ComickUser>()
            }
        }
    }

    /**
     * @throws ComickMissingScopesException Thrown when user does not grant offline_access or library:write
     */
    suspend fun getAccessToken(code: String): ComickOAuth {
        return withContext(Dispatchers.IO) {
            val formBody = FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("client_id", CLIENT_ID)
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("code_verifier", codeVerifier)
                .add("resource", RESOURCE_URL)
                .build()

            with(json) {
                val response = client.newCall(
                    POST("${OAUTH_URL}/token", body = formBody),
                )
                    .awaitSuccess()

                val body = response.body.string()
                if (!body.contains("refresh_token")) {
                    throw ComickMissingScopesException("Permission for ongoing synchronisation is required.")
                }

                val oauth = json.decodeFromString<ComickOAuth>(body)
                if (!oauth.scope.contains(LIBRARY_WRITE_SCOPE)) {
                    // Users may forget to enable this since it's off by default
                    throw ComickMissingScopesException(
                        "Permission to add/remove entries from your library is required.",
                    )
                }

                oauth
            }
        }
    }

    fun verifyOAuthState(state: String): Boolean = state == oauthStateParam

    companion object {
        internal const val CLIENT_ID = "ShrpogAUbwPIYroNDRnCazEHNZpxoRPT"
        internal const val REDIRECT_SCHEME = "app.animetail"
        internal const val REDIRECT_PATH = "/comick-auth"
        internal const val REDIRECT_URI = "$REDIRECT_SCHEME:$REDIRECT_PATH"

        internal fun isComickCallback(scheme: String?, path: String?): Boolean =
            scheme == REDIRECT_SCHEME && path == REDIRECT_PATH

        internal fun userAgent(): String = buildString {
            append("Animetail/v${BuildConfig.VERSION_NAME} ")
            append("(${BuildConfig.APPLICATION_ID}) (${BuildConfig.COMMIT_SHA}) ")
            append("(Android) (https://github.com/Animetailapp/Animetail)")
        }

        private const val LIBRARY_WRITE_SCOPE = "library:write"
        private const val SCOPES = "library:read $LIBRARY_WRITE_SCOPE offline_access"

        private const val MEDIA_TYPE_MANGA = "manga"
        private const val MEDIA_TYPE_ANIME = "anime"

        private const val OAUTH_URL = "https://comick.dev/api/auth/oauth2"
        private const val API_BASE_URL = "https://api.comick.dev"
        private const val RESOURCE_URL = "$API_BASE_URL/integrations/v1"

        private var codeVerifier: String = ""
        private var oauthStateParam: String = ""

        fun authUrl(): Uri = "$OAUTH_URL/authorize".toUri().buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", CLIENT_ID)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", SCOPES)
            .appendQueryParameter("resource", RESOURCE_URL)
            .appendQueryParameter("state", getOAuthStateParam())
            .appendQueryParameter("code_challenge", getPkceS256ChallengeCode())
            .appendQueryParameter("code_challenge_method", "S256")
            .build()

        fun refreshTokenRequest(refreshToken: String) = POST(
            "$OAUTH_URL/token",
            body = FormBody.Builder()
                .add("grant_type", "refresh_token")
                .add("client_id", CLIENT_ID)
                .add("refresh_token", refreshToken)
                .add("resource", RESOURCE_URL)
                .build(),
            headers = headersOf(
                "Accept",
                jsonMime.toString(),
            ),
        )

        private fun getOAuthStateParam(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            oauthStateParam = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes)

            return oauthStateParam
        }

        private fun getPkceS256ChallengeCode(): String {
            // Comick requires an actually conformant PKCE process, unlike MAL
            // 1. create verifier
            // 2. create challenge from verifier (S256 hash -> base64 URL encode)
            // 3. send challenge to /authorize
            // 4. send verifier for access tokens to /token
            val codes = PkceUtil.generateS256Codes()
            codeVerifier = codes.codeVerifier
            return codes.codeChallenge
        }
    }
}
