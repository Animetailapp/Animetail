package eu.kanade.domain.history

private const val CONTINUE_LIMIT = 10

/**
 * What the history screen shows: the unfinished titles on top and the timeline below.
 */
data class HistoryContent(
    val continueEntries: List<HistoryEntry>,
    val days: List<HistoryDay>,
) {
    val isEmpty: Boolean get() = days.isEmpty()

    companion object {
        /** Builds the content from entries sorted newest first. */
        fun from(entries: List<HistoryEntry>): HistoryContent = HistoryContent(
            continueEntries = entries.toContinueEntries(),
            days = entries.toHistoryDays(),
        )
    }
}

/**
 * Titles whose latest entry was left unfinished, newest first. An older unfinished episode of a title
 * whose latest one is finished is not offered, since the viewer already moved past it.
 */
fun List<HistoryEntry>.toContinueEntries(limit: Int = CONTINUE_LIMIT): List<HistoryEntry> {
    return distinctBy { it.titleId }
        .filter { !it.isSeen }
        .take(limit)
}
