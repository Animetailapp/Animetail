package eu.kanade.tachiyomi.data.subtitle

import eu.kanade.tachiyomi.data.subtitle.SubtitleException.Reason
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.net.URLEncoder
import java.util.Locale

/**
 * [OpenSubtitles.com](https://www.opensubtitles.com), used as its own
 * [Kodi add-on](https://github.com/opensubtitles/service.subtitles.opensubtitles-com) does. An
 * account is optional and raises the number of downloads allowed per day.
 */
internal class OpenSubtitlesProvider(
    client: OkHttpClient,
    private val json: Json,
    private val userAgent: String,
    private val baseUrl: HttpUrl = "https://api.opensubtitles.com/api/v1".toHttpUrl(),
    private val credentials: () -> Credentials,
) : SubtitleProvider {

    data class Credentials(val apiKey: String, val username: String = "", val password: String = "") {
        val hasAccount get() = username.isNotBlank() && password.isNotEmpty()

        // Kept out of any log
        override fun toString() = "Credentials"
    }

    /** Sends the key to OpenSubtitles only, also when it redirects elsewhere. */
    private val client = client.newBuilder()
        .addNetworkInterceptor { chain ->
            val request = chain.request()
            chain.proceed(
                if (request.url.host == baseUrl.host) request else request.newBuilder().removeHeader("Api-Key").build(),
            )
        }
        .build()

    private data class Login(val credentials: Credentials, val token: String, val expiresAt: Long)

    @Volatile
    private var login: Login? = null

    override val name = "OpenSubtitles"

    override val isConfigured get() = credentials().apiKey.isNotBlank()

    override suspend fun search(query: SubtitleQuery): List<SubtitleResult> {
        // Sorted, lowercase and with + for spaces: anything else is answered with a redirect
        val parameters = buildMap {
            query.episode?.let { put("episode_number", it.toString()) }
            languageCodes(query.languages).takeIf { it.isNotEmpty() }?.let { put("languages", it.joinToString(",")) }
            put("query", query.title.lowercase(Locale.ROOT))
            query.season?.let { put("season_number", it.toString()) }
        }.toSortedMap()
        val url = baseUrl.newBuilder()
            .addPathSegment("subtitles")
            .apply {
                parameters.forEach { (key, value) ->
                    addEncodedQueryParameter(key, URLEncoder.encode(value, "UTF-8").replace("%2C", ","))
                }
            }
            .build()
        return client.fetch(request(url, credentials()).build()) { response ->
            response.throwIfRefused()
            response.json<JsonObject>(json)["data"].elements()
                .mapNotNull { it.objectOrNull()?.get("attributes").objectOrNull()?.toResult(query) }
        }
    }

    private fun JsonObject.toResult(query: SubtitleQuery): SubtitleResult? {
        // Only translates signs, or a few foreign lines
        if (flag("foreign_parts_only")) return null
        val file = this["files"].elements().firstOrNull().objectOrNull()
        val feature = this["feature_details"].objectOrNull()
        val isSameEpisode = query.episode == null || feature.int("episode_number") == query.episode
        val isSameSeason = query.episode == null || feature.int("season_number") == (query.season ?: 1)
        val isSameShow = listOf("parent_title", "title", "movie_name").any {
            isSameTitle(feature.string(it), query.title)
        }
        return SubtitleResult(
            provider = this@OpenSubtitlesProvider.name,
            reference = file.string("file_id") ?: return null,
            language = string("language") ?: return null,
            release = string("release") ?: file.string("file_name") ?: feature.string("movie_name").orEmpty(),
            hearingImpaired = flag("hearing_impaired"),
            machineTranslated = flag("machine_translated") || flag("ai_translated"),
            isExactMatch = isSameShow && isSameEpisode && isSameSeason,
        )
    }

    override suspend fun download(result: SubtitleResult): DownloadedSubtitle {
        val credentials = credentials()
        val link = try {
            requestLink(result, credentials, token(credentials))
        } catch (e: SubtitleException) {
            // The token may have been revoked early
            if (e.reason != Reason.INVALID_LOGIN || !credentials.hasAccount || login == null) throw e
            login = null
            requestLink(result, credentials, token(credentials))
        }
        val url = link.toHttpUrlOrNull()?.takeIf { it.isHttps || it.host == baseUrl.host }
            ?: throw SubtitleException(Reason.UNAVAILABLE)
        // The link is to a file server, which must not get the key
        return client.fetch(Request.Builder().url(url).header("User-Agent", userAgent).build()) { response ->
            if (!response.isSuccessful) throw SubtitleException(Reason.UNAVAILABLE)
            response.subtitle(encoding = null, result.language)
        }
    }

    private suspend fun requestLink(result: SubtitleResult, credentials: Credentials, token: String?): String {
        val fileId = result.reference.toLongOrNull() ?: throw SubtitleException(Reason.UNAVAILABLE)
        val body = buildJsonObject {
            put("file_id", fileId)
            put("sub_format", "srt")
        }
        val request = request(baseUrl.newBuilder().addPathSegment("download").build(), credentials)
            .apply { token?.let { header("Authorization", "Bearer $it") } }
            .post(body.toString().toRequestBody(JSON_TYPE))
            .build()
        return client.fetch(request) { response ->
            response.throwIfRefused()
            response.json<JsonObject>(json).string("link")
                ?: throw SubtitleException(Reason.UNAVAILABLE)
        }
    }

    private suspend fun token(credentials: Credentials): String? {
        if (!credentials.hasAccount) return null
        login?.takeIf { it.credentials == credentials && it.expiresAt > System.currentTimeMillis() }
            ?.let { return it.token }
        val body = buildJsonObject {
            put("username", credentials.username.trim())
            put("password", credentials.password)
        }
        val request = request(baseUrl.newBuilder().addPathSegment("login").build(), credentials)
            .post(body.toString().toRequestBody(JSON_TYPE))
            .build()
        val token = client.fetch(request) { response ->
            // 400 is for an email in place of the username
            if (response.code == 400) throw SubtitleException(Reason.INVALID_LOGIN)
            response.throwIfRefused()
            response.json<JsonObject>(json).string("token")
                ?: throw SubtitleException(Reason.UNAVAILABLE)
        }
        login = Login(credentials, token, System.currentTimeMillis() + TOKEN_LIFETIME_MS)
        return token
    }

    private fun request(url: HttpUrl, credentials: Credentials) = Request.Builder()
        .url(url)
        .header("Api-Key", credentials.apiKey.trim())
        .header("User-Agent", userAgent)
        .header("Accept", "application/json")

    private fun Response.throwIfRefused() {
        if (isSuccessful) return
        throw SubtitleException(
            when (code) {
                401 -> Reason.INVALID_LOGIN
                403 -> Reason.INVALID_KEY
                406 -> Reason.QUOTA
                429 -> Reason.RATE_LIMIT
                else -> Reason.UNAVAILABLE
            },
        )
    }

    internal companion object {
        private val JSON_TYPE = "application/json".toMediaType()

        // Valid for a day; renewed a little earlier
        private const val TOKEN_LIFETIME_MS = 20L * 60 * 60 * 1000

        /** OpenSubtitles splits Portuguese and Chinese by region and has no code for either as a whole. */
        fun languageCodes(languages: List<String>): List<String> = languages.flatMap { tag ->
            when (val code = tag.lowercase(Locale.ROOT)) {
                "pt" -> listOf("pt-pt", "pt-br")
                "zh" -> listOf("zh-cn", "zh-tw")
                "pt-pt", "pt-br", "zh-cn", "zh-tw" -> listOf(code)
                else -> listOf(code.substringBefore('-'))
            }
        }.distinct().sorted()
    }
}
