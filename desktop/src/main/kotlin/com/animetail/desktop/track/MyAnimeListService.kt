package com.animetail.desktop.track

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.data.track.myanimelist.dto.MALAnimeSearchResult
import eu.kanade.tachiyomi.data.track.myanimelist.dto.MALOAuth
import eu.kanade.tachiyomi.data.track.myanimelist.dto.MALSearchResult
import eu.kanade.tachiyomi.data.track.myanimelist.dto.MALUser
import eu.kanade.tachiyomi.util.PkceUtil
import eu.kanade.tachiyomi.util.defaultJson
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

data class MalTokenResponse(
    val accessToken: String,
    val refreshToken: String,
)

data class MalMediaResult(
    val id: Long,
    val title: String,
    val coverUrl: String?,
    val totalCount: Int,
    val siteUrl: String,
)

class MyAnimeListService(private val client: OkHttpClient) {

    @Volatile
    private var codeVerifier: String = ""

    @Volatile
    private var loopbackServer: OAuthLoopbackServer? = null

    fun createAuthUrl(): String {
        codeVerifier = PkceUtil.generateCodeVerifier()
        val encoded = URLEncoder.encode(codeVerifier, Charsets.UTF_8)
        return "$BASE_OAUTH_URL/authorize?client_id=$CLIENT_ID" +
            "&code_challenge=$encoded&code_challenge_method=plain&response_type=code"
    }

    fun startLoopbackListener(port: Int = 8765, onCode: (String) -> Unit) {
        stopLoopbackListener()
        val server = OAuthLoopbackServer(port, onCode)
        server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        loopbackServer = server
    }

    fun stopLoopbackListener() {
        runCatching { loopbackServer?.stop() }
        loopbackServer = null
    }

    suspend fun exchangeCode(authCode: String): MalTokenResponse = withContext(Dispatchers.IO) {
        val form = FormBody.Builder()
            .add("client_id", CLIENT_ID)
            .add("code", authCode.trim())
            .add("code_verifier", codeVerifier)
            .add("grant_type", "authorization_code")
            .build()
        val req = Request.Builder().url("$BASE_OAUTH_URL/token").post(form).build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) error("MAL OAuth HTTP ${resp.code}: $body")
            val oauth = defaultJson.decodeFromString<MALOAuth>(body)
            MalTokenResponse(
                accessToken = oauth.accessToken,
                refreshToken = oauth.refreshToken,
            )
        }
    }

    suspend fun getCurrentUser(accessToken: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$BASE_API_URL/users/@me")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) error("MAL HTTP ${resp.code}: $body")
            defaultJson.decodeFromString<MALUser>(body).name
        }
    }

    suspend fun search(accessToken: String, mediaType: MediaType, query: String): List<MalMediaResult> = withContext(
        Dispatchers.IO,
    ) {
        val endpoint = if (mediaType == MediaType.ANIME) "anime" else "manga"
        val fields = if (mediaType == MediaType.ANIME) {
            "id,title,main_picture,num_episodes,status,media_type,start_date"
        } else {
            "id,title,main_picture,num_chapters,status,media_type,start_date"
        }
        val encoded = URLEncoder.encode(query.take(64), Charsets.UTF_8)
        val req = Request.Builder()
            .url("$BASE_API_URL/$endpoint?q=$encoded&nsfw=true&fields=$fields")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) error("MAL HTTP ${resp.code}: $body")
            if (mediaType == MediaType.ANIME) {
                defaultJson.decodeFromString<MALAnimeSearchResult>(body).data.map { (node) ->
                    MalMediaResult(
                        id = node.id,
                        title = node.title,
                        coverUrl = node.covers?.large?.ifBlank { node.covers?.medium }?.ifBlank { null },
                        totalCount = node.numEpisodes.toInt(),
                        siteUrl = "https://myanimelist.net/anime/${node.id}",
                    )
                }
            } else {
                defaultJson.decodeFromString<MALSearchResult>(body).data.map { (node) ->
                    MalMediaResult(
                        id = node.id,
                        title = node.title,
                        coverUrl = node.covers?.large?.ifBlank { node.covers?.medium }?.ifBlank { null },
                        totalCount = node.numChapters.toInt(),
                        siteUrl = "https://myanimelist.net/manga/${node.id}",
                    )
                }
            }
        }
    }

    suspend fun updateProgress(
        accessToken: String,
        mediaType: MediaType,
        remoteId: Long,
        progress: Int,
        status: String? = null,
    ) = withContext(Dispatchers.IO) {
        val endpoint = if (mediaType == MediaType.ANIME) "anime" else "manga"
        val progressField = if (mediaType == MediaType.ANIME) "num_watched_episodes" else "num_chapters_read"
        val formBuilder = FormBody.Builder().add(progressField, progress.coerceAtLeast(0).toString())
        if (!status.isNullOrBlank()) formBuilder.add("status", status)
        val req = Request.Builder()
            .url("$BASE_API_URL/$endpoint/$remoteId/my_list_status")
            .header("Authorization", "Bearer $accessToken")
            .patch(formBuilder.build())
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("MAL update HTTP ${resp.code}: ${resp.body.string()}")
            }
        }
    }

    private class OAuthLoopbackServer(
        port: Int,
        private val onCode: (String) -> Unit,
    ) : NanoHTTPD("127.0.0.1", port) {
        override fun serve(session: IHTTPSession): Response {
            val code = session.parms["code"]
            return if (!code.isNullOrBlank()) {
                onCode(code)
                val html = LocaleManager.trOrDefault(
                    "desktop_err_mal_connected_html",
                    "<html><body style='font-family:sans-serif;background:#1b1b1f;color:#eee;padding:40px'><h2>Animetail connected to MyAnimeList</h2><p>You can close this window now.</p></body></html>",
                )
                newFixedLengthResponse(Response.Status.OK, "text/html", html)
            } else {
                newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Missing code parameter")
            }
        }
    }

    companion object {
        private const val CLIENT_ID = "18e5087eaeef557833a075a4d30d2afe"
        private const val BASE_OAUTH_URL = "https://myanimelist.net/v1/oauth2"
        private const val BASE_API_URL = "https://api.myanimelist.net/v2"
    }
}
