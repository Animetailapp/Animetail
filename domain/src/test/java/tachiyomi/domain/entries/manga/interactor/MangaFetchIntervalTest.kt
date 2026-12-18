package tachiyomi.domain.entries.manga.interactor

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.items.chapter.model.Chapter
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Execution(ExecutionMode.CONCURRENT)
class MangaFetchIntervalTest {

    private val testTime = LocalDateTime.parse("2020-01-01T00:00:00")
    private val testTimeZone = TimeZone.UTC
    private var chapter = Chapter.create().copy(
        dateFetch = testTime.toInstant(testTimeZone).toEpochMilliseconds(),
        dateUpload = testTime.toInstant(testTimeZone).toEpochMilliseconds(),
    )

    private val getChaptersByMangaId = mockk<GetChaptersByMangaId>()
    private val fetchInterval = MangaFetchInterval(getChaptersByMangaId)

    @Test
    fun `returns default interval of 7 days when not enough distinct days`() {
        val chaptersWithUploadDate = (1..50).map {
            chapterWithTime(chapter, 1.days)
        }
        fetchInterval.calculateInterval(chaptersWithUploadDate, testTimeZone) shouldBe 7

        val chaptersWithoutUploadDate = chaptersWithUploadDate.map {
            it.copy(dateUpload = 0L)
        }
        fetchInterval.calculateInterval(chaptersWithoutUploadDate, testTimeZone) shouldBe 7
    }

    @Test
    fun `returns interval based on more recent chapters`() {
        val oldChapters = (1..5).map {
            chapterWithTime(chapter, (it * 7).days) // Would have interval of 7 days
        }
        val newChapters = (1..10).map {
            chapterWithTime(chapter, oldChapters.lastUploadDate() + it.days)
        }

        val chapters = oldChapters + newChapters

        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 1
    }

    @Test
    fun `returns interval based on smaller subset of recent chapters if very few chapters`() {
        val oldChapters = (1..3).map {
            chapterWithTime(chapter, (it * 7).days)
        }
        // Significant gap between chapters
        val newChapters = (1..3).map {
            chapterWithTime(chapter, oldChapters.lastUploadDate() + 365.days + (it * 7).days)
        }

        val chapters = oldChapters + newChapters

        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 7
    }

    @Test
    fun `returns interval of 7 days when multiple chapters in 1 day`() {
        val chapters = (1..10).map {
            chapterWithTime(chapter, 10.hours)
        }
        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 7
    }

    @Test
    fun `returns interval of 7 days when multiple chapters in 2 days`() {
        val chapters = (1..2).map {
            chapterWithTime(chapter, 1.days)
        } +
            (1..5).map {
                chapterWithTime(chapter, 2.days)
            }
        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 7
    }

    @Test
    fun `returns interval of 1 day when chapters are released every 1 day`() {
        val chapters = (1..20).map {
            chapterWithTime(chapter, it.days)
        }
        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 1
    }

    @Test
    fun `returns interval of 1 day when delta is less than 1 day`() {
        val chapters = (1..20).map {
            chapterWithTime(chapter, (15 * it).hours)
        }
        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 1
    }

    @Test
    fun `returns interval of 2 days when chapters are released every 2 days`() {
        val chapters = (1..20).map {
            chapterWithTime(chapter, (2 * it).days)
        }
        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 2
    }

    @Test
    fun `returns interval with floored value when interval is decimal`() {
        val chaptersWithUploadDate = (1..5).map {
            chapterWithTime(chapter, (25 * it).hours)
        }
        fetchInterval.calculateInterval(chaptersWithUploadDate, testTimeZone) shouldBe 1

        val chaptersWithoutUploadDate = chaptersWithUploadDate.map {
            it.copy(dateUpload = 0L)
        }
        fetchInterval.calculateInterval(chaptersWithoutUploadDate, testTimeZone) shouldBe 1
    }

    @Test
    fun `returns interval of 1 day when chapters are released just below every 2 days`() {
        val chapters = (1..20).map {
            chapterWithTime(chapter, (43 * it).hours)
        }
        fetchInterval.calculateInterval(chapters, testTimeZone) shouldBe 2
    }

    @Test
    fun `daily custom interval moves nextUpdate forward when it is inside the window`() = runTest {
        val today = testTime.toInstant(testTimeZone).toEpochMilliseconds()
        val manga = Manga.create().copy(fetchInterval = -1, nextUpdate = today)

        val update = fetchInterval.withFetchInterval(manga, testTime, testTimeZone, window(testTime))

        update.nextUpdate shouldBe today + 1.days.inWholeMilliseconds
    }

    @Test
    fun `automatic interval keeps nextUpdate when it is inside the window`() = runTest {
        val today = testTime.toInstant(testTimeZone).toEpochMilliseconds()
        val manga = Manga.create().copy(fetchInterval = 3, nextUpdate = today)
        coEvery { getChaptersByMangaId.await(any(), any()) } returns emptyList()

        val update = fetchInterval.withFetchInterval(manga, testTime, testTimeZone, window(testTime))

        update.nextUpdate shouldBe today
    }

    @Test
    fun `synced manga without last update counts from its newest chapter`() = runTest {
        val today = testTime.toInstant(testTimeZone).toEpochMilliseconds()
        val chapters = (0..3).map { chapterWithTime(chapter, (-4 - 7 * it).days) }
        val manga = Manga.create().copy(fetchInterval = 7, lastUpdate = 0)
        coEvery { getChaptersByMangaId.await(any(), any()) } returns chapters

        val update = fetchInterval.withFetchInterval(manga, testTime, testTimeZone, window(testTime))

        update.nextUpdate shouldBe today + 3.days.inWholeMilliseconds
    }

    @Test
    fun `last update stays the anchor for manga that have one`() = runTest {
        val today = testTime.toInstant(testTimeZone).toEpochMilliseconds()
        val chapters = (0..3).map { chapterWithTime(chapter, (-4 - 7 * it).days) }
        val manga = Manga.create().copy(fetchInterval = 7, lastUpdate = today - 1.days.inWholeMilliseconds)
        coEvery { getChaptersByMangaId.await(any(), any()) } returns chapters

        val update = fetchInterval.withFetchInterval(manga, testTime, testTimeZone, window(testTime))

        update.nextUpdate shouldBe today + 6.days.inWholeMilliseconds
    }

    @Test
    fun `chapters dated in the future or undated are not used as the anchor`() = runTest {
        val farFuture = System.currentTimeMillis() + 30.days.inWholeMilliseconds
        val manga = Manga.create().copy(fetchInterval = 7, lastUpdate = 0)
        coEvery { getChaptersByMangaId.await(any(), any()) } returns emptyList()
        val fallback = fetchInterval.withFetchInterval(manga, testTime, testTimeZone, window(testTime))

        coEvery { getChaptersByMangaId.await(any(), any()) } returns listOf(
            chapter.copy(dateUpload = farFuture),
            chapter.copy(dateUpload = 0),
        )
        val update = fetchInterval.withFetchInterval(manga, testTime, testTimeZone, window(testTime))

        update.nextUpdate shouldBe fallback.nextUpdate
    }

    private fun window(dateTime: LocalDateTime) = fetchInterval.getWindow(dateTime.date, testTimeZone)

    private fun chapterWithTime(chapter: Chapter, duration: Duration): Chapter {
        val newTime = testTime.toInstant(testTimeZone).plus(duration).toEpochMilliseconds()
        return chapter.copy(dateFetch = newTime, dateUpload = newTime)
    }

    private fun List<Chapter>.lastUploadDate() =
        last().dateUpload.toDuration(DurationUnit.MILLISECONDS)
}
