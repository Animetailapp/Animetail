package com.animetail.desktop.track

import com.animetail.desktop.data.TrackerIds
import eu.kanade.tachiyomi.util.PkceUtil
import eu.kanade.tachiyomi.util.defaultJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Real OAuth2 authorization URLs & token exchange matching Android's `data/track` APIs.
 * Accepts either a raw authorization code/token OR a full callback URL (`animetail://...`).
 */
object TrackerOAuthHelper {

    private val pkceVerifiers = ConcurrentHashMap<Long, String>()

    fun buildAuthUrl(trackerId: Long): String? = when (trackerId) {
        TrackerIds.MANGA_BAKA -> {
            val pkce = PkceUtil.generateS256Codes()
            pkceVerifiers[trackerId] = pkce.codeVerifier
            val state = UUID.randomUUID().toString()
            "https://mangabaka.org/auth/oauth2/authorize" +
                "?client_id=$MANGABAKA_CLIENT_ID" +
                "&code_challenge=${enc(pkce.codeChallenge)}" +
                "&code_challenge_method=S256" +
                "&response_type=code" +
                "&scope=${enc("library.read library.write offline_access openid")}" +
                "&redirect_uri=${enc(MANGABAKA_REDIRECT_URI)}" +
                "&state=${enc(state)}"
        }

        TrackerIds.SHIKIMORI -> {
            "https://shikimori.one/oauth/authorize" +
                "?client_id=$SHIKIMORI_CLIENT_ID" +
                "&redirect_uri=${enc(SHIKIMORI_REDIRECT_URI)}" +
                "&response_type=code"
        }

        TrackerIds.BANGUMI -> {
            "https://bgm.tv/oauth/authorize" +
                "?client_id=$BANGUMI_CLIENT_ID" +
                "&response_type=code" +
                "&redirect_uri=${enc(BANGUMI_REDIRECT_URI)}"
        }

        TrackerIds.SIMKL -> {
            val pkce = PkceUtil.generateS256Codes()
            pkceVerifiers[trackerId] = pkce.codeVerifier
            val state = UUID.randomUUID().toString()
            "https://simkl.com/oauth2/authorize" +
                "?response_type=code" +
                "&client_id=$SIMKL_CLIENT_ID" +
                "&redirect_uri=${enc(SIMKL_REDIRECT_URI)}" +
                "&scope=${enc("media:read media:write")}" +
                "&state=${enc(state)}" +
                "&code_challenge=${enc(pkce.codeChallenge)}" +
                "&code_challenge_method=S256"
        }

        TrackerIds.TRAKT -> {
            "https://trakt.tv/oauth/authorize" +
                "?response_type=code" +
                "&client_id=$TRAKT_CLIENT_ID" +
                "&redirect_uri=${enc(TRAKT_REDIRECT_URI)}" +
                "&scope=public"
        }

        TrackerIds.HIKKA -> {
            "https://hikka.io/oauth" +
                "?reference=$HIKKA_CLIENT_REFERENCE" +
                "&scope=${enc("readlist,read:user-details")}"
        }

        TrackerIds.COMICK -> {
            val pkce = PkceUtil.generateS256Codes()
            pkceVerifiers[trackerId] = pkce.codeVerifier
            val state = UUID.randomUUID().toString()
            "https://comick.dev/api/auth/oauth2/authorize" +
                "?response_type=code" +
                "&client_id=$COMICK_CLIENT_ID" +
                "&redirect_uri=${enc(COMICK_REDIRECT_URI)}" +
                "&scope=${enc("library:read library:write offline_access")}" +
                "&resource=${enc("https://api.comick.dev/integrations/v1")}" +
                "&state=${enc(state)}" +
                "&code_challenge=${enc(pkce.codeChallenge)}" +
                "&code_challenge_method=S256"
        }

        else -> null
    }

    /**
     * Extracts `code`, `access_token`, or `reference` from a pasted callback URI, or returns trimmed raw input.
     */
    fun extractCodeOrToken(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (!trimmed.contains("://") && !trimmed.contains("code=") && !trimmed.contains("access_token=")) {
            return trimmed
        }
        val queryAndFragment = runCatching {
            val uri = URI(trimmed)
            listOfNotNull(uri.rawQuery, uri.rawFragment).joinToString("&")
        }.getOrDefault(trimmed.substringAfter('?', "").replace('#', '&'))
        val params = queryAndFragment.split('&')
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else part.substring(0, idx) to URLDecoder.decode(part.substring(idx + 1), Charsets.UTF_8)
            }
            .toMap()
        return params["code"]
            ?: params["access_token"]
            ?: params["reference"]
            ?: params["token"]
            ?: trimmed
    }

    suspend fun exchangeCodeForToken(
        client: OkHttpClient,
        trackerId: Long,
        rawInput: String,
    ): String = withContext(Dispatchers.IO) {
        val code = extractCodeOrToken(rawInput)
        val req = when (trackerId) {
            TrackerIds.MANGA_BAKA -> {
                val verifier = pkceVerifiers[trackerId].orEmpty()
                if (verifier.isBlank()) return@withContext code
                Request.Builder()
                    .url("https://mangabaka.org/auth/oauth2/token")
                    .post(
                        FormBody.Builder()
                            .add("client_id", MANGABAKA_CLIENT_ID)
                            .add("code", code)
                            .add("code_verifier", verifier)
                            .add("code_challenge_method", "S256")
                            .add("grant_type", "authorization_code")
                            .add("redirect_uri", MANGABAKA_REDIRECT_URI)
                            .add("scope", "library.read library.write offline_access openid")
                            .build(),
                    )
                    .build()
            }

            TrackerIds.SHIKIMORI -> {
                Request.Builder()
                    .url("https://shikimori.one/oauth/token")
                    .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
                    .post(
                        FormBody.Builder()
                            .add("grant_type", "authorization_code")
                            .add("client_id", SHIKIMORI_CLIENT_ID)
                            .add("client_secret", SHIKIMORI_CLIENT_SECRET)
                            .add("code", code)
                            .add("redirect_uri", SHIKIMORI_REDIRECT_URI)
                            .build(),
                    )
                    .build()
            }

            TrackerIds.BANGUMI -> {
                Request.Builder()
                    .url("https://bgm.tv/oauth/access_token")
                    .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
                    .post(
                        FormBody.Builder()
                            .add("grant_type", "authorization_code")
                            .add("client_id", BANGUMI_CLIENT_ID)
                            .add("client_secret", BANGUMI_CLIENT_SECRET)
                            .add("code", code)
                            .add("redirect_uri", BANGUMI_REDIRECT_URI)
                            .build(),
                    )
                    .build()
            }

            TrackerIds.SIMKL -> {
                val verifier = pkceVerifiers[trackerId].orEmpty()
                if (verifier.isBlank()) return@withContext code
                Request.Builder()
                    .url("https://api.simkl.com/oauth2/token")
                    .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
                    .post(
                        FormBody.Builder()
                            .add("grant_type", "authorization_code")
                            .add("client_id", SIMKL_CLIENT_ID)
                            .add("redirect_uri", SIMKL_REDIRECT_URI)
                            .add("code", code)
                            .add("code_verifier", verifier)
                            .build(),
                    )
                    .build()
            }

            TrackerIds.TRAKT -> {
                val body = JSONObject()
                    .put("code", code)
                    .put("client_id", TRAKT_CLIENT_ID)
                    .put("client_secret", TRAKT_CLIENT_SECRET)
                    .put("redirect_uri", TRAKT_REDIRECT_URI)
                    .put("grant_type", "authorization_code")
                    .toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
                Request.Builder()
                    .url("https://api.trakt.tv/oauth/token")
                    .header("User-Agent", UnifiedTrackerManager.DESKTOP_USER_AGENT)
                    .post(body)
                    .build()
            }

            TrackerIds.COMICK -> {
                val verifier = pkceVerifiers[trackerId].orEmpty()
                if (verifier.isBlank()) return@withContext code
                Request.Builder()
                    .url("https://comick.dev/api/auth/oauth2/token")
                    .header("Accept", "application/json")
                    .post(
                        FormBody.Builder()
                            .add("grant_type", "authorization_code")
                            .add("client_id", COMICK_CLIENT_ID)
                            .add("redirect_uri", COMICK_REDIRECT_URI)
                            .add("code", code)
                            .add("code_verifier", verifier)
                            .add("resource", "https://api.comick.dev/integrations/v1")
                            .build(),
                    )
                    .build()
            }

            else -> return@withContext code
        }

        client.newCall(req).execute().use { resp ->
            val text = resp.body.string()
            if (!resp.isSuccessful) {
                error("OAuth HTTP ${resp.code}: $text")
            }
            val obj = defaultJson.decodeFromString<JsonObject>(text)
            obj["access_token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: error("OAuth response missing access_token")
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, Charsets.UTF_8)

    private const val MANGABAKA_CLIENT_ID = "qHfLySYDKrngmdqtuUZOvUCicAVybGeT"
    private const val MANGABAKA_REDIRECT_URI = "animetail://mangabaka-auth"

    private const val SHIKIMORI_CLIENT_ID = "aOAYRqOLwxpA8skpcQIXetNy4cw2rn2fRzScawlcQ5U"
    private const val SHIKIMORI_CLIENT_SECRET = "jqjmORn6bh2046ulkm4lHEwJ3OA1RmO3FD2sR9f6Clw"
    private const val SHIKIMORI_REDIRECT_URI = "animetail://shikimori-auth"

    private const val BANGUMI_CLIENT_ID = "bgm293165b66d7e58156"
    private const val BANGUMI_CLIENT_SECRET = "21d5f5c19ac24b4bc9c855ffa2387030"
    private const val BANGUMI_REDIRECT_URI = "animetail://bangumi-auth"

    private const val SIMKL_CLIENT_ID = "481dd45c9ae20a6140c8370ab8551d11e28a6e209ea60ecbaaf3f026e5b65722"
    private const val SIMKL_REDIRECT_URI = "animetail://simkl-auth"

    private const val TRAKT_CLIENT_ID = "8c0053aa008708d212e8d6651194866455110802f33c8ba82c5e7ee5f15d3a16"
    private const val TRAKT_CLIENT_SECRET = "24b1314e8a6f0176eb6c4249c72381e7aa1ef91f64743293676476a461fb20d4"
    private const val TRAKT_REDIRECT_URI = "animetail://trakt-auth"

    private const val HIKKA_CLIENT_REFERENCE = "56bd4306-e440-4307-864a-8c702d580cd2"

    private const val COMICK_CLIENT_ID = "ShrpogAUbwPIYroNDRnCazEHNZpxoRPT"
    private const val COMICK_REDIRECT_URI = "app.animetail:/comick-auth"
}
