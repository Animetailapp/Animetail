package eu.kanade.tachiyomi.data.connections.discord.log

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

private const val MAX_LINES = 25
private val summaryTime = LocalTime.of(20, 0)

/** How long is left until the next Sunday at 20:00. */
internal fun timeUntilNextSummary(now: ZonedDateTime): Duration {
    val thisWeek = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).with(summaryTime)
    return Duration.between(now, if (thisWeek > now) thisWeek else thisWeek.plusWeeks(1))
}

/** One line per entry. Only the first ones are listed, [more] says how many were left out. */
internal fun summaryText(lines: List<String>, more: (Int) -> String): String {
    if (lines.size <= MAX_LINES) return lines.joinToString("\n")
    return (lines.take(MAX_LINES) + more(lines.size - MAX_LINES)).joinToString("\n")
}
