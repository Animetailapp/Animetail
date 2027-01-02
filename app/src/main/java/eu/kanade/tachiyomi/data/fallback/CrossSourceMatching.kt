package eu.kanade.tachiyomi.data.fallback

import mihon.feature.migration.list.search.SearchEntry
import kotlin.math.abs

/**
 * The decisions behind the cross-source fallback that don't need a source: whether a title search
 * result can be used without asking, which season of a multi-season entry is the anime's, and
 * which episodes of the fallback entry are the episode being played or downloaded.
 */
object CrossSourceMatching {

    /** A title this similar to the anime's (0 to 1, see the migration's smart search) is trusted. */
    const val CONFIDENT_SIMILARITY = 0.9

    /** ... as long as the next candidate is at least this much less similar. */
    const val CONFIDENT_MARGIN = 0.1

    /** How many candidates the user is asked to choose from. */
    const val MAX_CANDIDATES = 6

    sealed interface TitleMatch<out T> {
        /** The search found nothing similar enough to the anime. */
        data object None : TitleMatch<Nothing>

        /** The best candidate stands out; it is used without asking. */
        data class Confident<T>(val entry: T) : TitleMatch<T>

        /** No candidate stands out; the user picks one of [candidates] (best first), or none. */
        data class Uncertain<T>(val candidates: List<T>) : TitleMatch<T>
    }

    /**
     * Decides on the title search results [ranked] (best first) for an anime titled [animeTitle].
     * The best one is trusted only when it is very similar to the anime's title, has the same
     * numbers in it (so "Show Season 3" is never taken for "Show Season 2") and is clearly ahead
     * of the next one: two entries with the same title (TV and movie, sub and dub entries) are
     * left to the user.
     */
    fun <T> decide(ranked: List<SearchEntry<T>>, animeTitle: String, title: (T) -> String): TitleMatch<T> {
        val best = ranked.firstOrNull() ?: return TitleMatch.None
        val runnerUp = ranked.getOrNull(1)
        val standsOut = runnerUp == null || best.distance - runnerUp.distance >= CONFIDENT_MARGIN
        val sameNumbers = numbersIn(title(best.entry)) == numbersIn(animeTitle)
        return if (best.distance >= CONFIDENT_SIMILARITY && standsOut && sameNumbers) {
            TitleMatch.Confident(best.entry)
        } else {
            TitleMatch.Uncertain(ranked.take(MAX_CANDIDATES).map { it.entry })
        }
    }

    private val numberRegex = Regex("""\d+""")

    /** The numbers in a title, ignoring leading zeros, e.g. [2] for "Show 2nd Season". */
    internal fun numbersIn(title: String): List<Long> {
        return numberRegex.findAll(title).mapNotNull { it.value.toLongOrNull() }.toList()
    }

    private val seasonPatterns = listOf(
        // "Season 2", "season2"
        Regex("""\bseason\s*(\d+)\b""", RegexOption.IGNORE_CASE),
        // "2nd Season"
        Regex("""\b(\d+)(?:st|nd|rd|th)\s+season\b""", RegexOption.IGNORE_CASE),
        // "Show S2" at the end
        Regex("""\bS(\d+)\s*$"""),
    )

    /**
     * The season the anime is, to pick it from a fallback entry that lists seasons: its season
     * number when it is a season of a parent entry, else a "Season N" in its title, else 1.
     */
    fun targetSeason(title: String, seasonNumber: Double, isSeasonEntry: Boolean): Double {
        if (isSeasonEntry && seasonNumber > 0) return seasonNumber
        return seasonPatterns.firstNotNullOfOrNull { pattern ->
            pattern.find(title)?.groupValues?.get(1)?.toDoubleOrNull()
        } ?: 1.0
    }

    /**
     * The season of a multi-season fallback entry numbered exactly [target], or null when there is
     * none or more than one: a season is never guessed.
     */
    fun <T> pickSeason(seasons: List<T>, target: Double, seasonNumber: (T) -> Double): T? {
        return seasons.filter { sameNumber(seasonNumber(it), target) }.singleOrNull()
    }

    /**
     * The episodes of the fallback entry with exactly the episode number [target], in their order.
     * Several can match (separate sub and dub episodes); none matches an unknown number (negative).
     * Episodes are only matched by number, never by position, so an entry numbered differently
     * (absolute numbering, a season starting at 13) yields nothing rather than a wrong episode.
     */
    fun <T> episodesNumbered(episodes: List<T>, target: Double, episodeNumber: (T) -> Double): List<T> {
        if (target < 0) return emptyList()
        return episodes.filter { sameNumber(episodeNumber(it), target) }
    }

    private fun sameNumber(a: Double, b: Double) = a >= 0 && abs(a - b) < 1e-6
}
