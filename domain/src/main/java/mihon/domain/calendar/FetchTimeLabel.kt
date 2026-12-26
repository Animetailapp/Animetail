package mihon.domain.calendar

import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** How long ago an update was fetched, at the precision that is useful for its age. */
sealed interface FetchTimeLabel {
    data object JustNow : FetchTimeLabel
    data class MinutesAgo(val minutes: Int) : FetchTimeLabel
    data class HoursAgo(val hours: Int) : FetchTimeLabel

    /** Fetched on an earlier day, whose day header already names the day. */
    data class TimeOfDay(val time: LocalTime) : FetchTimeLabel
}

/**
 * Labels an update fetched at [fetchedAtMillis]: relative while it happened today, the time of day
 * otherwise.
 */
fun fetchTimeLabel(fetchedAtMillis: Long, now: Instant, zone: TimeZone): FetchTimeLabel {
    val fetchedAt = Instant.fromEpochMilliseconds(fetchedAtMillis)
    val elapsedMinutes = (now - fetchedAt).inWholeMinutes
    if (elapsedMinutes < 1) return FetchTimeLabel.JustNow
    if (elapsedMinutes < MINUTES_PER_HOUR) return FetchTimeLabel.MinutesAgo(elapsedMinutes.toInt())

    val fetchedLocal = fetchedAt.toLocalDateTime(zone)
    if (fetchedLocal.date == now.toLocalDateTime(zone).date) {
        return FetchTimeLabel.HoursAgo((elapsedMinutes / MINUTES_PER_HOUR).toInt())
    }
    return FetchTimeLabel.TimeOfDay(fetchedLocal.time)
}

private const val MINUTES_PER_HOUR = 60
