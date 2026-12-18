package mihon.domain.upcoming

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The day an entry's next episode or chapter should come out, [today] or later, or `null` when none is expected.
 *
 * The stored next update counts from the day the app found the newest item, which can be days after it came out,
 * and it isn't recomputed until the next library update, so the calendar showed entries a few days late or not at
 * all. Counting whole release intervals from the newest upload lands on the release day instead. Custom intervals,
 * entries without upload dates and entries that stopped releasing keep the stored next update.
 *
 * @param latestUpload when the newest item came out, in epoch milliseconds; 0 when the source doesn't say.
 * @param interval the entry's release interval in days; negative when the user chose it.
 * @param nextUpdate the stored next update, in epoch milliseconds.
 */
fun expectedReleaseDate(
    latestUpload: Long,
    interval: Int,
    nextUpdate: Long,
    today: LocalDate,
    timeZone: TimeZone,
): LocalDate? {
    val date = releaseDateFromUpload(latestUpload, interval, today, timeZone)
        ?: nextUpdate.takeIf { it > 0 }?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(timeZone).date }
    return date?.takeIf { it >= today }
}

private fun releaseDateFromUpload(latestUpload: Long, interval: Int, today: LocalDate, timeZone: TimeZone): LocalDate? {
    if (latestUpload <= 0 || interval <= 0) return null
    val lastRelease = Instant.fromEpochMilliseconds(latestUpload).toLocalDateTime(timeZone).date
    val daysSinceRelease = lastRelease.daysUntil(today).coerceAtLeast(0)
    if (daysSinceRelease > interval * (MISSED_RELEASES_LIMIT + 1)) return null
    val releases = (daysSinceRelease + interval - 1) / interval
    return lastRelease.plus(releases * interval, DateTimeUnit.DAY)
}

private const val MISSED_RELEASES_LIMIT = 3
