package mihon.domain.upcoming.anime.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.animesource.model.SAnime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import mihon.domain.upcoming.anime.model.UpcomingAnime
import mihon.domain.upcoming.latestNumber
import mihon.domain.upcoming.model.Release
import mihon.domain.upcoming.releaseNumberOn
import mihon.domain.upcoming.releaseSchedule
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import tachiyomi.domain.track.anime.repository.AnimeTrackRepository
import kotlin.time.Clock

@Inject
class GetUpcomingAnime(
    private val animeRepository: AnimeRepository,
    private val episodeRepository: EpisodeRepository,
    private val trackRepository: AnimeTrackRepository,
) {

    private val includedStatuses = setOf(
        SAnime.ONGOING.toLong(),
        SAnime.PUBLISHING_FINISHED.toLong(),
        SAnime.COMPLETED.toLong(),
        SAnime.UPCOMING.toLong(),
    )

    /** Each release day of the library anime, from today through the next [SCHEDULE_MONTHS] months, soonest first. */
    suspend fun subscribe(
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<UpcomingAnime>> {
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(timeZone)
        val until = today.plus(SCHEDULE_MONTHS, DateTimeUnit.MONTH)
        val since = today.minus(UPLOAD_HISTORY_DAYS, DateTimeUnit.DAY).atStartOfDayIn(timeZone).toEpochMilliseconds()
        return combine(
            animeRepository.getUpcomingAnime(
                includedStatuses,
                excludedCategories = excludedCategories,
                includedCategories = includedCategories,
            ),
            episodeRepository.getRecentReleasesOfLibrary(since),
            trackRepository.getAnimeTracksAsFlow(),
        ) { library, recentReleases, tracks ->
            val trackedTotals = tracks.groupBy { it.animeId }
                .mapValues { (_, animeTracks) -> animeTracks.maxOf { it.totalEpisodes }.toInt() }
            val now = Clock.System.now().epochSeconds
            library
                .flatMap { anime ->
                    val releases = recentReleases[anime.id].orEmpty()
                    // Without a future airing time the stored episode is a placeholder or already aired.
                    val trackerNext = anime.nextEpisodeToAir.takeIf { anime.nextEpisodeAiringAt > now } ?: 0
                    val releaseDays = releaseSchedule(
                        releases = releases,
                        total = trackedTotals[anime.id]?.takeIf { it > 0 } ?: estimatedSeasonLength(releases),
                        nextUpdate = anime.nextUpdate,
                        finished = anime.status == SAnime.COMPLETED.toLong(),
                        today = today,
                        until = until,
                        timeZone = timeZone,
                    )
                    val firstEpisode = releaseDays.firstOrNull()
                        ?.let { releaseNumberOn(it, releases, trackerNext, timeZone) }
                    releaseDays.mapIndexed { index, date -> UpcomingAnime(anime, date, firstEpisode?.plus(index)) }
                }
                .sortedWith(compareBy({ it.releaseDate }, { it.anime.title }))
        }
    }

    /**
     * Without a tracker total, the season is taken to end with the cour the latest episode is in. A 12-episode season
     * then shows one week too many instead of months.
     */
    private fun estimatedSeasonLength(releases: List<Release>): Int? {
        val latest = latestNumber(releases).takeIf { it > 0 } ?: return null
        return (latest + COUR_EPISODES - 1) / COUR_EPISODES * COUR_EPISODES
    }

    private companion object {
        const val SCHEDULE_MONTHS = 3
        const val UPLOAD_HISTORY_DAYS = 120
        const val COUR_EPISODES = 13
    }
}
