package mihon.feature.upcoming.anime

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import tachiyomi.domain.entries.anime.model.Anime
import kotlin.time.Instant

/**
 * The local time the tracker says the next episode airs, or null when it is unknown or falls on another day than
 * [date]. Release dates can come from the predicted schedule, in which case the tracker's time doesn't apply.
 */
fun Anime.airingTimeOn(date: LocalDate, zone: TimeZone = TimeZone.currentSystemDefault()): LocalTime? {
    if (nextEpisodeToAir <= 0 || nextEpisodeAiringAt <= 0L) return null
    val airing = Instant.fromEpochSeconds(nextEpisodeAiringAt).toLocalDateTime(zone)
    return airing.time.takeIf { airing.date == date }
}
