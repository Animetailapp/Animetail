package eu.kanade.domain.history

/** Adds [historyIds] to the selection, or takes them out when all of them were already in it. */
fun Set<Long>.toggled(historyIds: List<Long>): Set<Long> =
    if (containsAll(historyIds)) this - historyIds.toSet() else this + historyIds

/** The entries picked in the timeline, in the order it shows them. */
fun HistoryContent.selectedEntries(historyIds: Set<Long>): List<HistoryEntry> =
    allEntries().filter { it.historyId in historyIds }

fun HistoryContent.allEntries(): List<HistoryEntry> = days.flatMap { day -> day.rows.flatMap { it.entries } }

/**
 * The order to play a selection in: the titles as the history shows them and the episodes of each from first to last.
 * An episode opened on several days is played once.
 */
fun List<HistoryEntry>.inPlaybackOrder(): List<HistoryEntry> =
    distinctBy { it.itemId }
        .groupBy { it.titleId }
        .values
        .flatMap { entries -> entries.sortedWith(compareBy({ it.number }, { it.viewedAt })) }
