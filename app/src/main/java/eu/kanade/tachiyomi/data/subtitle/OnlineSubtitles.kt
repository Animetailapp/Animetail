package eu.kanade.tachiyomi.data.subtitle

import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.anime.model.AnimeTrack
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

/** Searches subtitles on the websites the user has an API key for, and keeps the ones chosen. */
@Inject
@SingleIn(AppScope::class)
class OnlineSubtitles(
    networkHelper: NetworkHelper,
    json: Json,
    private val preferences: SubtitlePreferences,
    private val episodeSubtitles: EpisodeSubtitles,
    private val getTracks: GetAnimeTracks,
    private val trackerManager: TrackerManager,
) {
    private val client by lazy { networkHelper.client.forCredentials() }
    private val wyzie by lazy {
        WyzieSubtitleProvider(client, json, USER_AGENT) { preferences.wyzieApiKey().get() }
    }
    private val providers: List<SubtitleProvider> by lazy {
        listOf(
            wyzie,
            OpenSubtitlesProvider(client, json, USER_AGENT) {
                OpenSubtitlesProvider.Credentials(
                    apiKey = preferences.openSubtitlesApiKey().get(),
                    username = preferences.openSubtitlesUsername().get(),
                    password = preferences.openSubtitlesPassword().get(),
                )
            },
        )
    }

    /**
     * Keeps the user's own Wyzie key in [text] once Wyzie accepts it.
     *
     * @return why it wasn't kept, or null when it was.
     */
    suspend fun saveWyzieKey(text: String): SubtitleException.Reason? {
        val key = WyzieSubtitleProvider.keyIn(text) ?: return SubtitleException.Reason.INVALID_KEY
        try {
            wyzie.checkKey(key)
        } catch (e: SubtitleException) {
            // A key whose requests are used up is still a good one
            if (e.reason != SubtitleException.Reason.QUOTA) return e.reason
        }
        preferences.wyzieApiKey().set(key)
        return null
    }

    val hasProviders: Boolean get() = providers.any { it.isConfigured }

    /** The search for [episode] to start from; the user can correct it. */
    suspend fun queryFor(anime: Anime, episode: Episode): SubtitleQuery {
        val tracks = if (anime.id >= 0) getTracks.await(anime.id) else emptyList()
        fun idOn(trackerId: Long) = tracks.firstOrNull { it.trackerId == trackerId }?.let(AnimeTrack::remoteId)
            ?.takeIf { it > 0 }
        return subtitleQuery(
            animeTitle = anime.title,
            episodeNumber = episode.episodeNumber,
            languages = preferredLanguages(preferences.preferredSubLanguages().get()),
            ids = AnimeIds(
                aniList = idOn(TrackerManager.ANILIST),
                myAnimeList = idOn(trackerManager.myAnimeList.id),
                kitsu = idOn(TrackerManager.KITSU),
            ),
        )
    }

    suspend fun search(query: SubtitleQuery): SubtitleSearch = searchAll(providers, query)

    /** Downloads [result] and keeps it for [episode]. Throws [SubtitleException]. */
    suspend fun pick(result: SubtitleResult, anime: Anime, episode: Episode, source: AnimeSource?): StoredSubtitle {
        return episodeSubtitles.savePicked(anime, episode, source, download(result), result.language)
    }

    private suspend fun download(result: SubtitleResult) = providers.first { it.name == result.provider }
        .download(result)

    /**
     * Gives the finished download in [directory] the subtitle picked for the episode while streaming,
     * or else, when the user turned that on, the best one found online. Never throws for a failure.
     */
    suspend fun onEpisodeDownloaded(anime: Anime, episode: Episode, directory: UniFile) {
        try {
            if (episodeSubtitles.addToDownload(anime, episode, directory)) return
            if (!preferences.downloadOnlineSubtitles().get() || !hasProviders) return
            withTimeoutOrNull(AUTOMATIC_TIMEOUT) {
                val query = queryFor(anime, episode)
                // Specials are numbered differently everywhere
                val best = if (query.episode == null) null else bestAutomaticMatch(search(query).results)
                if (best == null) {
                    logcat { "No online subtitle for ${anime.title} - ${episode.name}" }
                } else {
                    episodeSubtitles.saveAutomatic(anime, episode, directory, download(best), best.language)
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Couldn't add an online subtitle to ${anime.title} - ${episode.name}" }
        }
    }

    internal companion object {
        private const val USER_AGENT = "Animetail v${BuildConfig.VERSION_NAME}"
        private val AUTOMATIC_TIMEOUT = 60.seconds
        private val PROVIDER_TIMEOUT = 30.seconds

        /** Searches all [providers] with a key at once; one failing leaves the others' results. */
        suspend fun searchAll(providers: List<SubtitleProvider>, query: SubtitleQuery): SubtitleSearch =
            coroutineScope {
                val searches = providers.filter { it.isConfigured }.map { provider ->
                    async {
                        try {
                            withTimeoutOrNull(PROVIDER_TIMEOUT) { SubtitleSearch(provider.search(query)) }
                                ?: SubtitleSearch.failed(provider, SubtitleException.Reason.UNAVAILABLE)
                        } catch (e: SubtitleException) {
                            logcat(LogPriority.WARN) { "Subtitle search on ${provider.name} failed: ${e.reason}" }
                            SubtitleSearch.failed(provider, e.reason)
                        }
                    }
                }.awaitAll()
                SubtitleSearch(
                    results = sorted(searches.flatMap { it.results }, query.languages),
                    failures = searches.flatMap { it.failures },
                )
            }

        /** Preferred languages first, each provider's own order kept within the same quality. */
        private fun sorted(results: List<SubtitleResult>, languages: List<String>): List<SubtitleResult> =
            results.sortedWith(
                compareBy<SubtitleResult> { result ->
                    languages.indexOfFirst { matchesLanguage(result.language, it) }.takeIf { it >= 0 } ?: Int.MAX_VALUE
                }
                    .thenBy { !it.isExactMatch }
                    .thenBy { it.machineTranslated }
                    .thenBy { it.hearingImpaired },
            )

        private fun matchesLanguage(tag: String, wanted: String): Boolean =
            tag.equals(wanted, ignoreCase = true) ||
                ('-' !in wanted && LanguageTags.normalize(tag) == LanguageTags.normalize(wanted))

        // No one checks it before it plays, so a subtitle that may be of another show isn't taken
        fun bestAutomaticMatch(results: List<SubtitleResult>): SubtitleResult? =
            results.firstOrNull { it.isExactMatch && !it.machineTranslated }

        /** The tags in the comma separated [preference], or the device's language. */
        fun preferredLanguages(preference: String, device: Locale = Locale.getDefault()): List<String> =
            preference.split(',').mapNotNull(::languageTag).distinct().ifEmpty { listOf(device.language) }

        /** [value] with its language as ISO 639-1, keeping the region: `eng` to `en`, `pt_br` to `pt-BR`. */
        private fun languageTag(value: String): String? {
            val language = LanguageTags.normalize(value) ?: return null
            val region = Locale.forLanguageTag(value.trim().replace('_', '-')).country
            return if (region.isEmpty()) language else "$language-$region"
        }

        private val SEASON = Regex(
            """[\s:,-]*(?:\bseason\s*(\d{1,2})\b|\b(\d{1,2})(?:st|nd|rd|th)\s+season\b|\bs(\d{1,2})$)""",
            RegexOption.IGNORE_CASE,
        )

        /**
         * The providers list shows without their season, which sources put in the title.
         */
        fun subtitleQuery(
            animeTitle: String,
            episodeNumber: Double,
            languages: List<String>,
            ids: AnimeIds,
        ): SubtitleQuery {
            val season = SEASON.find(animeTitle.trim())
            val title = season?.let { animeTitle.trim().removeRange(it.range).trim() }?.ifEmpty { null }
            val number = season?.takeIf { title != null }
                ?.groupValues?.drop(1)?.firstNotNullOfOrNull(String::toIntOrNull)
            return SubtitleQuery(
                title = title ?: animeTitle.trim(),
                season = number,
                episode = episodeNumber.toInt().takeIf { it >= 0 && it.toDouble() == episodeNumber },
                languages = languages,
                ids = ids,
                isSeasonGuessed = number != null,
            )
        }

        private val LANGUAGES = listOf(
            "ar", "bg", "bn", "ca", "cs", "da", "de", "el", "en", "es", "et", "eu", "fa", "fi", "fr", "gl", "he", "hi",
            "hr", "hu", "id", "it", "ja", "ko", "lt", "lv", "mk", "ms", "nl", "no", "pl", "pt", "pt-BR", "ro", "ru",
            "sk", "sl", "sq", "sr", "sv", "ta", "te", "th", "tl", "tr", "uk", "ur", "vi", "zh", "zh-CN", "zh-TW",
        )

        /** The languages offered to search in, the [preferred] ones first. */
        fun languagesToOffer(preferred: List<String>): List<String> =
            (preferred + LANGUAGES.sortedBy { languageName(it) }).distinct()

        fun languageName(tag: String): String = Locale.forLanguageTag(tag).displayName.ifEmpty { tag }
            .replaceFirstChar { it.titlecase() }
    }
}

/** What the providers found, and which of them failed. */
data class SubtitleSearch(
    val results: List<SubtitleResult> = emptyList(),
    val failures: List<Failure> = emptyList(),
) {
    data class Failure(val provider: String, val reason: SubtitleException.Reason)

    internal companion object {
        fun failed(provider: SubtitleProvider, reason: SubtitleException.Reason) =
            SubtitleSearch(failures = listOf(Failure(provider.name, reason)))
    }
}
