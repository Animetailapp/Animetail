package eu.kanade.tachiyomi.data.subtitle

import eu.kanade.tachiyomi.data.subtitle.SubtitleException.Reason
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** [Wyzie Subs](https://docs.wyzie.io/subs/usage/direct), described by `https://sub.wyzie.io/openapi.json`. */
internal class WyzieSubtitleProvider(
    private val client: OkHttpClient,
    private val json: Json,
    private val userAgent: String,
    private val baseUrl: HttpUrl = "https://sub.wyzie.io".toHttpUrl(),
    private val apiKey: () -> String,
) : SubtitleProvider {

    override val name = NAME

    override val isConfigured get() = apiKey().isNotBlank()

    override suspend fun search(query: SubtitleQuery): List<SubtitleResult> {
        val trackerId = with(query.ids) {
            when {
                aniList != null -> "anilist" to aniList
                myAnimeList != null -> "mal" to myAnimeList
                kitsu != null -> "kitsu" to kitsu
                else -> null
            }
        }
        if (trackerId != null) {
            // The episode alone is mapped to its season, which is surer than one guessed from the title
            val results = search(query, isExactMatch = true) {
                addQueryParameter(trackerId.first, trackerId.second.toString())
                query.season?.takeUnless { query.isSeasonGuessed || query.episode == null }
                    ?.let { addQueryParameter("season", it.toString()) }
                query.episode?.let { addQueryParameter("episode", it.toString()) }
            }
            if (results != null) return results
        }

        val title = findTitle(query) ?: return emptyList()
        return search(query, isExactMatch = title.isExact && (!title.isMovie || query.episode in setOf(null, 1))) {
            addQueryParameter("id", title.id)
            // Only accepted together
            query.episode?.takeUnless { title.isMovie }?.let {
                addQueryParameter("season", (query.season ?: 1).toString())
                addQueryParameter("episode", it.toString())
            }
        }.orEmpty()
    }

    /** Throws [SubtitleException] with [Reason.INVALID_KEY] when Wyzie refuses [key]. */
    suspend fun checkKey(key: String) {
        val url = baseUrl.newBuilder()
            .addPathSegment("search")
            .addQueryParameter("id", KNOWN_TITLE_ID)
            .addQueryParameter("key", key)
            .build()
        client.fetch(request(url)) { response -> if (response.code != 404) response.throwIfRefused() }
    }

    /** @return null when the anime's tracker id isn't known to Wyzie. */
    private suspend fun search(
        query: SubtitleQuery,
        isExactMatch: Boolean,
        match: HttpUrl.Builder.() -> Unit,
    ): List<SubtitleResult>? {
        val url = baseUrl.newBuilder()
            .addPathSegment("search")
            .apply(match)
            .apply {
                if (query.languages.isNotEmpty()) addQueryParameter("language", query.languages.joinToString(","))
            }
            .addQueryParameter("format", SubtitleFormat.entries.flatMap { it.extensions }.joinToString(","))
            .addQueryParameter("key", apiKey().trim())
            .build()
        return client.fetch(request(url)) { response ->
            if (response.code == 404) {
                val isUnknownAnime = "anime" in response.errorMessage().lowercase()
                return@fetch if (isUnknownAnime) null else emptyList()
            }
            response.throwIfRefused()
            response.json<JsonArray>(json)
                .mapNotNull { it.objectOrNull()?.toResult(isExactMatch) }
        }
    }

    private fun JsonObject.toResult(isExactMatch: Boolean): SubtitleResult? {
        return SubtitleResult(
            provider = this@WyzieSubtitleProvider.name,
            reference = string("url") ?: return null,
            language = string("language") ?: return null,
            release = string("release") ?: string("fileName") ?: string("media").orEmpty(),
            hearingImpaired = flag("isHearingImpaired"),
            machineTranslated = flag("machine") || flag("ai"),
            encoding = string("encoding"),
            isExactMatch = isExactMatch,
        )
    }

    private data class Title(val id: String, val isMovie: Boolean, val isExact: Boolean)

    /** Looks [query]'s title up, which needs no key. */
    private suspend fun findTitle(query: SubtitleQuery): Title? {
        val url = baseUrl.newBuilder()
            .addPathSegments("api/tmdb/search")
            .addQueryParameter("q", query.title)
            .build()
        val found = client.fetch(request(url)) { response ->
            response.throwIfRefused()
            response.json<JsonObject>(json)["results"].elements()
                .mapNotNull { it.objectOrNull() }
                .mapNotNull { title ->
                    Title(
                        id = title.string("id") ?: return@mapNotNull null,
                        isMovie = title.string("mediaType") == "movie",
                        isExact = isSameTitle(title.string("title"), query.title) ||
                            isSameTitle(title.string("originalTitle"), query.title),
                    )
                }
        }
        // An episode is of a show, so a movie of the same name comes after
        return found.minWithOrNull(compareBy({ !it.isExact }, { it.isMovie != (query.episode == null) }))
    }

    override suspend fun download(result: SubtitleResult): DownloadedSubtitle {
        val url = result.reference.toHttpUrlOrNull()?.takeIf { it.host == baseUrl.host && it.scheme == baseUrl.scheme }
            ?: throw SubtitleException(Reason.UNAVAILABLE)
        return client.fetch(request(url)) { response ->
            response.throwIfRefused()
            response.subtitle(result.encoding, result.language)
        }
    }

    private fun request(url: HttpUrl) = Request.Builder().url(url).header("User-Agent", userAgent).build()

    private fun Response.throwIfRefused() {
        if (isSuccessful) return
        throw SubtitleException(
            when (code) {
                401, 403 -> Reason.INVALID_KEY
                402 -> Reason.QUOTA
                429 -> if ("daily" in errorMessage().lowercase()) Reason.QUOTA else Reason.RATE_LIMIT
                else -> Reason.UNAVAILABLE
            },
        )
    }

    private fun Response.errorMessage(): String = try {
        val error = json.parseToJsonElement(peekBody(MAX_ERROR_BYTES).string()).objectOrNull()
        "${error.string("message").orEmpty()} ${error.string("details").orEmpty()}"
    } catch (_: IllegalArgumentException) {
        ""
    }

    companion object {
        const val NAME = "Wyzie"
        const val KEY_URL = "https://sub.wyzie.io/redeem"

        // Any title does: only whether the search is refused matters
        private const val KNOWN_TITLE_ID = "286217"
        private val KEY = Regex("[A-Za-z0-9._~-]{8,200}")

        /** The key in [text], or null if it can't be one, so nothing else copied is ever sent. */
        fun keyIn(text: String): String? = text.trim().takeIf { it.matches(KEY) }

        private const val MAX_ERROR_BYTES = 16L * 1024
    }
}
