package mihon.domain.upcoming

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import mihon.domain.upcoming.model.Release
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
 * The schedule stops after the items left before [total]. A finished entry, or one that already reached its total,
 * expects nothing more, but a finale released today still shows today.
 *
 * @param releases the entry's recent items, in any order.
 * @param total how many items the entry has in all, or `null` when unknown.
 * @param nextUpdate the stored next update, in epoch milliseconds.
 * @param finished whether the source marks the entry as completed.
 */
fun releaseSchedule(
    releases: List<Release>,
    total: Int?,
    nextUpdate: Long,
    finished: Boolean,
    today: LocalDate,
    until: LocalDate,
    timeZone: TimeZone,
): List<LocalDate> {
    val releaseDays = releases.map { it.uploadedAt.toLocalDate(timeZone) }.distinct().sortedDescending()
    val lastRelease = releaseDays.firstOrNull()
    val remaining = total?.let { it - latestNumber(releases) }
    if (finished || (remaining != null && remaining <= 0)) return listOfNotNull(today.takeIf { it == lastRelease })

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
        .take(remaining ?: Int.MAX_VALUE)
        .toList()
}

/**
 * The number of the item released on [day], the first day of the schedule, or `null` when it can't be told. The source's
 * own numbering comes first: trackers may count differently or be ahead of it.
 *
 * @param fallbackNext the next item number when the [releases] have none, 0 when unknown.
 */
fun releaseNumberOn(day: LocalDate, releases: List<Release>, fallbackNext: Int, timeZone: TimeZone): Int? {
    val next = latestNumber(releases).takeIf { it > 0 }?.plus(1) ?: fallbackNext
    val alreadyReleased = releases.any { it.uploadedAt.toLocalDate(timeZone) == day }
    return (if (alreadyReleased) next - 1 else next).takeIf { it > 0 }
}

/** The highest whole item number released, 0 when the source doesn't number them. */
fun latestNumber(releases: List<Release>): Int = releases.maxOfOrNull { it.number }?.toInt()?.coerceAtLeast(0) ?: 0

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
