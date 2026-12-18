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
import mihon.domain.upcoming.releaseSchedule
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import kotlin.time.Clock

@Inject
class GetUpcomingAnime(
    private val animeRepository: AnimeRepository,
    private val episodeRepository: EpisodeRepository,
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
            episodeRepository.getRecentUploadsOfLibrary(since),
        ) { library, recentUploads ->
            library
                .flatMap { anime ->
                    releaseSchedule(
                        uploads = recentUploads[anime.id].orEmpty(),
                        nextUpdate = anime.nextUpdate,
                        finished = anime.status == SAnime.COMPLETED.toLong(),
                        today = today,
                        until = until,
                        timeZone = timeZone,
                    ).map { UpcomingAnime(anime, it) }
                }
                .sortedWith(compareBy({ it.releaseDate }, { it.anime.title }))
        }
    }

    private companion object {
        const val SCHEDULE_MONTHS = 3
        const val UPLOAD_HISTORY_DAYS = 120
    }
}
