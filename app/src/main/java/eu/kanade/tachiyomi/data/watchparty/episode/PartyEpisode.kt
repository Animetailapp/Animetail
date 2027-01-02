package eu.kanade.tachiyomi.data.watchparty.episode

import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.items.episode.model.Episode

/** What this device has of the episode the room watches. */
sealed interface PartyEpisode {
    /** The room doesn't watch anything yet. */
    data object None : PartyEpisode

    data object Searching : PartyEpisode

    /** It can be played right away. */
    data class Found(
        val animeId: Long,
        val episodeId: Long,
        val sourceName: String,
        val cover: AnimeCover,
        /** When the user chose it or its source goes on counting from another number. */
        val ownName: String? = null,
    ) : PartyEpisode

    /** The host chose the anime, and not an episode yet. */
    data class Planned(val animeId: Long, val sourceName: String, val cover: AnimeCover) : PartyEpisode

    /** The anime is there, but its source doesn't have the episode. */
    data class MissingEpisode(val animeId: Long, val sourceName: String, val cover: AnimeCover) : PartyEpisode

    /**
     * @param hasSource whether the extension the host uses is installed here.
     * @param suggestions what looks like it, for the user to say which one it is. Null while they are looked for.
     */
    data class NotFound(val hasSource: Boolean, val suggestions: List<PartyAnime>? = null) : PartyEpisode
}

/** Null when this device doesn't have the anime. */
val PartyEpisode.localAnimeId: Long?
    get() = when (this) {
        is PartyEpisode.Found -> animeId
        is PartyEpisode.Planned -> animeId
        is PartyEpisode.MissingEpisode -> animeId
        is PartyEpisode.None, is PartyEpisode.Searching, is PartyEpisode.NotFound -> null
    }

/**
 * Whether both are the same episode. Sources write titles differently, so only letters and numbers count.
 *
 * Seasons are often just called "Season 2", so their series has to be the same too when both are known.
 */
internal fun WatchedContent.isSameAs(other: WatchedContent): Boolean {
    val isSameSeries = seriesTitle == null || other.seriesTitle == null || seriesTitle.isSameTitle(other.seriesTitle)
    return isSameSeries && title.isSameTitle(other.title) && isSameEpisode(other.episodeNumber, other.episodeName)
}

internal fun WatchedContent.isSameEpisode(number: Double, name: String): Boolean =
    if (episodeNumber >= 0) episodeNumber == number else episodeName.isSameTitle(name)

/** Other versions of an episode can share its number, so the one with the same name goes first. */
internal fun List<Episode>.matching(content: WatchedContent): Episode? {
    val sameNumber = filter { content.isSameEpisode(it.episodeNumber, it.name) }
    return sameNumber.find { it.name.isSameTitle(content.episodeName) } ?: sameNumber.firstOrNull()
}

internal fun String.isSameTitle(other: String): Boolean {
    val comparable = comparable()
    // Titles with nothing but symbols would all look the same.
    return if (comparable.isEmpty()) trim() == other.trim() else comparable == other.comparable()
}

private fun String.comparable() = lowercase().filter(Char::isLetterOrDigit)

/** How much two titles look alike, from 0 to 1, by the words they share. */
internal fun String.likenessTo(other: String): Float {
    val words = words()
    val otherWords = other.words()
    if (words.isEmpty() || otherWords.isEmpty()) return 0f
    return 2f * words.intersect(otherWords).size / (words.size + otherWords.size)
}

private fun String.words(): Set<String> = lowercase().split(NOT_WORDS).filterTo(mutableSetOf(), String::isNotEmpty)

private val NOT_WORDS = Regex("[^\\p{L}\\p{N}]+")
