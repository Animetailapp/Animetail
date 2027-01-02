package mihon.feature.upcoming.anime

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import tachiyomi.domain.entries.anime.model.Anime
import kotlin.time.Instant

/** The episode that will air soonest, with the local day and time the tracker gives for it. */
data class NextAiring(val anime: Anime, val episode: Int, val date: LocalDate, val time: LocalTime)

/**
 * The anime whose tracker-reported airing is the closest one after [now], or null when none has a
 * known time still ahead.
 */
fun nextAiring(animes: Collection<Anime>, now: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): NextAiring? {
    val upcoming = animes
        .filter { it.nextEpisodeToAir > 0 && it.nextEpisodeAiringAt > now.epochSeconds }
        .minByOrNull { it.nextEpisodeAiringAt }
        ?: return null
    val airing = Instant.fromEpochSeconds(upcoming.nextEpisodeAiringAt).toLocalDateTime(zone)
    return NextAiring(upcoming, upcoming.nextEpisodeToAir, airing.date, airing.time)
}
