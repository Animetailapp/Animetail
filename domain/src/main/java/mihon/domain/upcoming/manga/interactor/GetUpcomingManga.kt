package mihon.domain.upcoming.manga.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import mihon.domain.upcoming.expectedReleaseDate
import mihon.domain.upcoming.manga.model.UpcomingManga
import tachiyomi.domain.entries.manga.repository.MangaRepository
import tachiyomi.domain.items.chapter.repository.ChapterRepository
import kotlin.time.Clock

@Inject
class GetUpcomingManga(
    private val mangaRepository: MangaRepository,
    private val chapterRepository: ChapterRepository,
) {

    private val includedStatuses = setOf(
        SManga.ONGOING.toLong(),
        SManga.PUBLISHING_FINISHED.toLong(),
        SManga.COMPLETED.toLong(),
    )

    /** The library manga expected from today on, soonest first. */
    suspend fun subscribe(
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<UpcomingManga>> {
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(timeZone)
        return combine(
            mangaRepository.getUpcomingManga(
                includedStatuses,
                excludedCategories = excludedCategories,
                includedCategories = includedCategories,
            ),
            chapterRepository.getLatestUploadsOfLibrary(),
        ) { library, latestUploads ->
            library
                .mapNotNull { manga ->
                    expectedReleaseDate(
                        latestUpload = latestUploads[manga.id] ?: 0L,
                        interval = manga.fetchInterval,
                        nextUpdate = manga.nextUpdate,
                        finished = manga.status == SManga.COMPLETED.toLong(),
                        today = today,
                        timeZone = timeZone,
                    )?.let { UpcomingManga(manga, it) }
                }
                .sortedWith(compareBy({ it.releaseDate }, { it.manga.title }))
        }
    }
}
