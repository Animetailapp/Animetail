package mihon.domain.upcoming

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The days from [today] through [until] when an entry should get a new episode or chapter.
 *
 * The stored next update and fetch interval describe when the app checks the source: they count from the day the
 * newest item was found, a skipped week doubles the interval, and a custom interval is whatever the user picked.
 * The calendar wants the release days instead, so the rhythm comes from the upload dates: the median gap
 * between recent release days, repeated from the newest one. Entries without enough upload dates, or that stopped
 * releasing, fall back to the stored next update.
 *
 * A finished entry expects nothing more, but a finale released today still shows today.
 *
 * @param uploads upload dates of the entry's recent items, in epoch milliseconds, in any order.
 * @param nextUpdate the stored next update, in epoch milliseconds.
 * @param finished whether the source marks the entry as completed.
 */
fun releaseSchedule(
    uploads: List<Long>,
    nextUpdate: Long,
    finished: Boolean,
    today: LocalDate,
    until: LocalDate,
    timeZone: TimeZone,
): List<LocalDate> {
    val releaseDays = uploads.map { it.toLocalDate(timeZone) }.distinct().sortedDescending()
    val lastRelease = releaseDays.firstOrNull()
    if (finished) return listOfNotNull(today.takeIf { it == lastRelease })

    val interval = releaseInterval(releaseDays)
    if (lastRelease == null || interval == null ||
        lastRelease.daysUntil(today) > interval * (MISSED_RELEASES_LIMIT + 1)
    ) {
        return listOfNotNull(nextUpdate.takeIf { it > 0 }?.toLocalDate(timeZone)?.takeIf { it in today..until })
    }

    val daysSinceRelease = lastRelease.daysUntil(today).coerceAtLeast(0)
    val next = lastRelease.plus((daysSinceRelease + interval - 1) / interval * interval, DateTimeUnit.DAY)
    return generateSequence(next) { it.plus(interval, DateTimeUnit.DAY) }
        .takeWhile { it <= until }
        .toList()
}

/**
 * The median gap in days between the newest release days. Late uploads and skipped weeks move single gaps, and two
 * items uploaded on consecutive days are a batch rather than a daily schedule unless every gap is like that.
 */
private fun releaseInterval(releaseDays: List<LocalDate>): Int? {
    val gaps = releaseDays.take(RECENT_RELEASES + 1).zipWithNext { newer, older -> older.daysUntil(newer) }
    val regularGaps = gaps.filter { it > 1 }.ifEmpty { gaps }.sorted()
    return regularGaps.getOrNull((regularGaps.size - 1) / 2)
}

private fun Long.toLocalDate(timeZone: TimeZone) = Instant.fromEpochMilliseconds(this).toLocalDateTime(timeZone).date

private const val RECENT_RELEASES = 5
private const val MISSED_RELEASES_LIMIT = 3
