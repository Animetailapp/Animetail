package tachiyomi.domain.library.service

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Whether [today] is a day an entry's next episode or chapter should come out, or the day after.
 *
 * The predicted next update counts from the day the newest item was found rather than from the day it
 * came out, so it drifts a day or more behind the real release and an update on the release day skips
 * the entry. A manual update also checks entries this returns `true` for.
 *
 * @param latestUpload when the newest item came out, in epoch milliseconds; 0 when the source doesn't say.
 * @param interval the entry's release interval in days. Only estimated (positive) intervals count: a
 * custom one is already due on the day it was set for.
 */
fun isExpectedReleaseDay(latestUpload: Long, interval: Int, today: LocalDate, zone: ZoneId): Boolean {
    if (latestUpload <= 0 || interval <= 0) return false
    val lastRelease = Instant.ofEpochMilli(latestUpload).atZone(zone).toLocalDate()
    val daysSinceRelease = ChronoUnit.DAYS.between(lastRelease, today)
    return daysSinceRelease >= interval && daysSinceRelease % interval <= 1
}
