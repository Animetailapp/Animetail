package eu.kanade.tachiyomi.data.watchparty.episode

import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent

/**
 * What the user said is the same as what the room watches.
 *
 * @param episodeShift how far its numbers are from those of the room, as some sources go on counting in each season.
 * @param episode the exact one, when it was chosen too. The next ones are found with [episodeShift].
 */
data class OwnChoice(val animeId: Long, val episodeShift: Double = 0.0, val episode: ChosenEpisode? = null) {
    val isShifted: Boolean get() = episodeShift != 0.0

    /** Only for what it was chosen for, as the room may have gone on since then. */
    fun episodeIdFor(content: WatchedContent): Long? = episode?.takeIf { it.content.isSameAs(content) }?.episodeId
}

/** @param content what the room was watching. */
data class ChosenEpisode(val content: WatchedContent, val episodeId: Long)

/** How far [episodeNumber] is from the one of the room, or 0 when either isn't known. */
internal fun WatchedContent.shiftTo(episodeNumber: Double): Double =
    if (this.episodeNumber >= 0 && episodeNumber >= 0) episodeNumber - this.episodeNumber else 0.0

/** As the entry of [choice] numbers it. */
internal fun WatchedContent.numberedAs(choice: OwnChoice): WatchedContent =
    if (episodeNumber < 0) this else copy(episodeNumber = episodeNumber + choice.episodeShift)
