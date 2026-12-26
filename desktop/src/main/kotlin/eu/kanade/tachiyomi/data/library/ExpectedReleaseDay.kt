package eu.kanade.tachiyomi.data.library

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Exact JVM port of Android `tachiyomi.domain.library.service.ExpectedReleaseDay`:
 * whether [today] is a day an entry's next episode or chapter should come out, or the day after.
 */
fun isExpectedReleaseDay(
    latestUpload: Long,
    interval: Int,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): Boolean {
    if (latestUpload <= 0L || interval <= 0) return false
    val normMillis = if (latestUpload < 10_000_000_000L) latestUpload * 1000L else latestUpload
    val lastRelease = Instant.ofEpochMilli(normMillis).atZone(zone).toLocalDate()
    val daysSinceRelease = ChronoUnit.DAYS.between(lastRelease, today)
    return daysSinceRelease >= interval && daysSinceRelease % interval <= 1L
}
