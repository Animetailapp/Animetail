package eu.kanade.tachiyomi.data.subtitle

/** A website subtitles are searched on and downloaded from, with an API key of the user's own. */
internal interface SubtitleProvider {
    val name: String

    /** Whether the user entered an API key; without one the provider is skipped. */
    val isConfigured: Boolean

    /** @throws SubtitleException when the provider refuses or fails the search. */
    suspend fun search(query: SubtitleQuery): List<SubtitleResult>

    /** @throws SubtitleException when the provider refuses or fails the download. */
    suspend fun download(result: SubtitleResult): DownloadedSubtitle
}

/**
 * What to search subtitles for.
 *
 * @property season null when unknown, as for episodes numbered across seasons.
 * @property episode null for movies.
 * @property isSeasonGuessed whether [season] was read from the anime's title rather than given by the user.
 * @property languages BCP 47 tags in order of preference.
 * @property ids the anime's ids on its trackers, which match it better than [title] does.
 */
data class SubtitleQuery(
    val title: String,
    val season: Int?,
    val episode: Int?,
    val languages: List<String>,
    val ids: AnimeIds = AnimeIds(),
    val isSeasonGuessed: Boolean = false,
)

data class AnimeIds(
    val aniList: Long? = null,
    val myAnimeList: Long? = null,
    val kitsu: Long? = null,
)

/**
 * @property reference what the provider needs to download the file: a link or a file id.
 * @property isExactMatch whether this is surely for the searched anime and episode: it was found by a
 * tracker id, or its title is the same.
 */
data class SubtitleResult(
    val provider: String,
    val reference: String,
    val language: String,
    val release: String,
    val hearingImpaired: Boolean = false,
    val machineTranslated: Boolean = false,
    val encoding: String? = null,
    val isExactMatch: Boolean = false,
)

/** A subtitle file as UTF-8 text with `\n` line endings. */
data class DownloadedSubtitle(val text: String, val format: SubtitleFormat)

class SubtitleException(val reason: Reason, cause: Throwable? = null) : Exception(reason.name, cause) {
    enum class Reason {
        INVALID_KEY,
        INVALID_LOGIN,

        /** The downloads or requests of the day are used up. */
        QUOTA,

        /** Too many requests at once; works again shortly. */
        RATE_LIMIT,

        /** The provider can't be reached, or answered with something unexpected. */
        UNAVAILABLE,

        /** The file isn't a text subtitle the player can show. */
        UNREADABLE_FILE,

        /** The subtitle can't be saved on the device. */
        STORAGE,
    }
}

/** Titles compare equal whatever their case, spacing and punctuation. */
internal fun isSameTitle(first: String?, second: String?): Boolean {
    fun normalized(title: String?) = title.orEmpty().lowercase().filter(Char::isLetterOrDigit)
    return normalized(first).isNotEmpty() && normalized(first) == normalized(second)
}
