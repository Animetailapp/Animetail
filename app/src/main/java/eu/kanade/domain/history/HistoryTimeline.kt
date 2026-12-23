package eu.kanade.domain.history

import eu.kanade.tachiyomi.util.lang.toLocalDate
import kotlinx.datetime.LocalDate

/** Every entry of one title within a day, newest first. */
data class HistoryRow(val entries: List<HistoryEntry>) {
    val latest: HistoryEntry get() = entries.first()
    val entryIds: List<Long> get() = entries.map { it.historyId }

    /** Episodes or chapters of the card that are still unseen; what "mark as seen" acts on. */
    val unseenItemIds: List<Long> get() = entries.filterNot { it.isSeen }.map { it.itemId }.distinct()
}

data class HistoryDay(
    val date: LocalDate,
    val rows: List<HistoryRow>,
)

/**
 * Splits entries sorted newest first into days, with one row per title inside a day ordered by the title's latest
 * entry.
 */
fun List<HistoryEntry>.toHistoryDays(
    dateOf: (epochMillis: Long) -> LocalDate = Long::toLocalDate,
): List<HistoryDay> {
    return groupConsecutiveBy { dateOf(it.viewedAt) }
        .map { (date, dayEntries) ->
            HistoryDay(date, dayEntries.groupBy { it.titleId }.values.map(::HistoryRow))
        }
}

private fun <K> List<HistoryEntry>.groupConsecutiveBy(
    keyOf: (HistoryEntry) -> K,
): List<Pair<K, List<HistoryEntry>>> {
    val groups = mutableListOf<Pair<K, MutableList<HistoryEntry>>>()
    for (entry in this) {
        val key = keyOf(entry)
        val last = groups.lastOrNull()
        if (last != null && last.first == key) {
            last.second.add(entry)
        } else {
            groups.add(key to mutableListOf(entry))
        }
    }
    return groups
}
