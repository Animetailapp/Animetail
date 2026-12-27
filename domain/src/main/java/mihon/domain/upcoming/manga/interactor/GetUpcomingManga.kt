package mihon.domain.upcoming.manga.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import mihon.domain.upcoming.manga.model.UpcomingManga
import mihon.domain.upcoming.releaseNumberOn
import mihon.domain.upcoming.releaseSchedule
import tachiyomi.domain.entries.manga.repository.MangaRepository
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import tachiyomi.domain.track.manga.repository.MangaTrackRepository
import kotlin.time.Clock

@Inject
class GetUpcomingManga(
    private val mangaRepository: MangaRepository,
    private val chapterRepository: ChapterRepository,
    private val trackRepository: MangaTrackRepository,
) {

    private val includedStatuses = setOf(
        SManga.ONGOING.toLong(),
        SManga.PUBLISHING_FINISHED.toLong(),
        SManga.COMPLETED.toLong(),
    )

    /** Each release day of the library manga, from today through the next [SCHEDULE_MONTHS] months, soonest first. */
    suspend fun subscribe(
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<UpcomingManga>> {
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(timeZone)
        val until = today.plus(SCHEDULE_MONTHS, DateTimeUnit.MONTH)
        val since = today.minus(UPLOAD_HISTORY_DAYS, DateTimeUnit.DAY).atStartOfDayIn(timeZone).toEpochMilliseconds()
        return combine(
            mangaRepository.getUpcomingManga(
                includedStatuses,
                excludedCategories = excludedCategories,
                includedCategories = includedCategories,
            ),
            chapterRepository.getRecentReleasesOfLibrary(since),
            chapterRepository.getLatestChapterNumbersOfLibrary(),
            trackRepository.getMangaTracksAsFlow(),
        ) { library, recentReleases, latestNumbers, tracks ->
            // Ongoing manga rarely have a known chapter count, so without one the schedule has no end.
            val trackedTotals = tracks.groupBy { it.mangaId }
                .mapValues { (_, mangaTracks) -> mangaTracks.maxOf { it.totalChapters }.toInt() }
            library
                .flatMap { manga ->
                    val releases = recentReleases[manga.id].orEmpty()
                    val releaseDays = releaseSchedule(
                        releases = releases,
                        total = trackedTotals[manga.id]?.takeIf { it > 0 },
                        nextUpdate = manga.nextUpdate,
                        finished = manga.status == SManga.COMPLETED.toLong(),
                        today = today,
                        until = until,
                        timeZone = timeZone,
                    )
                    val latestStored = latestNumbers[manga.id]?.toInt() ?: 0
                    val fallbackNext = if (latestStored > 0) latestStored + 1 else 0
                    val firstChapter = releaseDays.firstOrNull()
                        ?.let { releaseNumberOn(it, releases, fallbackNext, timeZone) }
                    releaseDays.mapIndexed { index, date -> UpcomingManga(manga, date, firstChapter?.plus(index)) }
                }
                .sortedWith(compareBy({ it.releaseDate }, { it.manga.title }))
        }
    }

    private companion object {
        const val SCHEDULE_MONTHS = 3
        const val UPLOAD_HISTORY_DAYS = 120
    }
}
