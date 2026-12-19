package tachiyomi.domain.entries.anime.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.AnimeUpdate
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.service.LibraryPreferences
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.absoluteValue

@Inject
class AnimeFetchInterval(
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
    private val libraryPreferences: LibraryPreferences,
) {

    suspend fun toAnimeUpdate(
        anime: Anime,
        dateTime: ZonedDateTime,
        window: Pair<Long, Long>,
    ): AnimeUpdate {
        val episodes = if (anime.fetchInterval < 0) emptyList() else getEpisodesByAnimeId.await(anime.id)
        val interval = anime.fetchInterval.takeIf { it < 0 } ?: calculateInterval(episodes, dateTime.zone)
        val currentWindow = if (window.first == 0L && window.second == 0L) {
            getWindow(ZonedDateTime.now())
        } else {
            window
        }
        val nextUpdate = calculateNextUpdate(anime, interval, dateTime, currentWindow, latestReleaseAt(anime, episodes))

        return AnimeUpdate(id = anime.id, nextUpdate = nextUpdate, fetchInterval = interval)
    }

    /**
     * Sets a user-chosen interval of [days]. The anime is due on the next update, so the new
     * interval counts from a check instead of from whenever the old one would have come.
     */
    fun customInterval(anime: Anime, days: Int, dateTime: ZonedDateTime): AnimeUpdate = AnimeUpdate(
        id = anime.id,
        fetchInterval = -days,
        nextUpdate = dateTime.toLocalDate().atStartOfDay(dateTime.zone).toEpochSecond() * 1000,
    )

    fun getWindow(dateTime: ZonedDateTime): Pair<Long, Long> {
        val today = dateTime.toLocalDate().atStartOfDay(dateTime.zone)
        val lowerBound = today.minusDays(GRACE_PERIOD)
        val upperBound = today.plusDays(GRACE_PERIOD)
        return Pair(lowerBound.toEpochSecond() * 1000, upperBound.toEpochSecond() * 1000 - 1)
    }

    internal fun calculateInterval(episodes: List<Episode>, zone: ZoneId): Int {
        val episodeWindow = if (episodes.size <= 8) 3 else 10

        val uploadDates = episodes.asSequence()
            .filter { it.dateUpload > 0L }
            .sortedByDescending { it.dateUpload }
            .map {
                ZonedDateTime.ofInstant(Instant.ofEpochMilli(it.dateUpload), zone)
                    .toLocalDate()
                    .atStartOfDay()
            }
            .distinct()
            .take(episodeWindow)
            .toList()

        val fetchDates = episodes.asSequence()
            .sortedByDescending { it.dateFetch }
            .map {
                ZonedDateTime.ofInstant(Instant.ofEpochMilli(it.dateFetch), zone)
                    .toLocalDate()
                    .atStartOfDay()
            }
            .distinct()
            .take(episodeWindow)
            .toList()

        val interval = when {
            // Enough upload date from source
            uploadDates.size >= 3 -> {
                val uploadDelta = uploadDates.last().until(uploadDates.first(), ChronoUnit.DAYS)
                val uploadPeriod = uploadDates.indexOf(uploadDates.last())
                uploadDelta.floorDiv(uploadPeriod).toInt()
            }

            // Enough fetch date from client
            fetchDates.size >= 3 -> {
                val fetchDelta = fetchDates.last().until(fetchDates.first(), ChronoUnit.DAYS)
                val uploadPeriod = fetchDates.indexOf(fetchDates.last())
                fetchDelta.floorDiv(uploadPeriod).toInt()
            }

            // Default to 7 days
            else -> 7
        }

        return interval.coerceIn(1, MAX_INTERVAL)
    }

    private fun calculateNextUpdate(
        anime: Anime,
        interval: Int,
        dateTime: ZonedDateTime,
        window: Pair<Long, Long>,
        latestReleaseAt: Long,
    ): Long {
        // A user-chosen interval counts from this check. Counting from the last new episode, like
        // an estimated one, lands a day past the window whenever the check falls on a due day.
        if (interval < 0) {
            return dateTime.toLocalDate().atStartOfDay(dateTime.zone)
                .plusDays(interval.absoluteValue.toLong())
                .toEpochSecond() * 1000
        }

        // AniList stores the airing time in seconds. A past or missing one falls through to the estimate.
        val airingAt = anime.nextEpisodeAiringAt * 1000
        if (libraryPreferences.useTrackerAiringTime.get() && airingAt > dateTime.toInstant().toEpochMilli()) {
            return airingAt
        }

        if (anime.nextUpdate in window.first.rangeTo(window.second + 1)) {
            return anime.nextUpdate
        }

        val latestDate = ZonedDateTime.ofInstant(
            if (latestReleaseAt > 0) Instant.ofEpochMilli(latestReleaseAt) else Instant.now(),
            dateTime.zone,
        )
            .toLocalDate()
            .atStartOfDay()
        val timeSinceLatest = ChronoUnit.DAYS.between(latestDate, dateTime).toInt()
        val cycle = timeSinceLatest.floorDiv(
            interval.absoluteValue.takeIf { interval < 0 }
                ?: increaseInterval(interval, timeSinceLatest, increaseWhenOver = 10),
        )
        return latestDate.plusDays((cycle + 1) * interval.absoluteValue.toLong()).toEpochSecond(dateTime.offset) * 1000
    }

    // last_update stays the anchor. Entries restored or synced from another device have none, and
    // counting from the check moves the prediction off the release day, so only then the newest
    // episode stands in. Sources that date episodes in the future or not at all fall back to the check.
    private fun latestReleaseAt(anime: Anime, episodes: List<Episode>): Long {
        if (anime.lastUpdate > 0) return anime.lastUpdate
        val now = System.currentTimeMillis()
        return episodes.maxOfOrNull { it.dateUpload.takeIf { date -> date in 1..now } ?: 0L } ?: 0L
    }

    private fun increaseInterval(delta: Int, timeSinceLatest: Int, increaseWhenOver: Int): Int {
        if (delta >= AnimeFetchInterval.MAX_INTERVAL) return AnimeFetchInterval.MAX_INTERVAL

        // double delta again if missed more than 9 check in new delta
        val cycle = timeSinceLatest.floorDiv(delta) + 1
        return if (cycle > increaseWhenOver) {
            increaseInterval(delta * 2, timeSinceLatest, increaseWhenOver)
        } else {
            delta
        }
    }

    companion object {
        const val MAX_INTERVAL = 28

        private const val GRACE_PERIOD = 1L
    }
}
