package tachiyomi.domain.entries.anime.interactor

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import tachiyomi.core.common.preference.Preference
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.service.LibraryPreferences
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.DurationUnit
import kotlin.time.toDuration
import kotlin.time.toJavaDuration

@Execution(ExecutionMode.CONCURRENT)
class AnimeFetchIntervalTest {

    private val testTime = ZonedDateTime.parse("2020-01-01T00:00:00Z")
    private val testZoneId = ZoneOffset.UTC
    private var episode = Episode.create().copy(
        dateFetch = testTime.toEpochSecond() * 1000,
        dateUpload = testTime.toEpochSecond() * 1000,
    )

    private val getEpisodesByAnimeId = mockk<GetEpisodesByAnimeId>()
    private val useTrackerAiringTime = mockk<Preference<Boolean>> { every { get() } returns true }
    private val libraryPreferences = mockk<LibraryPreferences> {
        every { useTrackerAiringTime } returns this@AnimeFetchIntervalTest.useTrackerAiringTime
    }
    private val fetchInterval = AnimeFetchInterval(getEpisodesByAnimeId, libraryPreferences)

    @Test
    fun `returns default interval of 7 days when not enough distinct days`() {
        val episodesWithUploadDate = (1..50).map {
            episodeWithTime(episode, 1.days)
        }
        fetchInterval.calculateInterval(episodesWithUploadDate, testZoneId) shouldBe 7

        val episodesWithoutUploadDate = episodesWithUploadDate.map {
            it.copy(dateUpload = 0L)
        }
        fetchInterval.calculateInterval(episodesWithoutUploadDate, testZoneId) shouldBe 7
    }

    @Test
    fun `returns interval based on more recent episodes`() {
        val oldEpisodes = (1..5).map {
            episodeWithTime(episode, (it * 7).days) // Would have interval of 7 days
        }
        val newEpisodes = (1..10).map {
            episodeWithTime(episode, oldEpisodes.lastUploadDate() + it.days)
        }

        val episodes = oldEpisodes + newEpisodes

        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 1
    }

    @Test
    fun `returns interval based on smaller subset of recent episodes if very few episodes`() {
        val oldEpisodes = (1..3).map {
            episodeWithTime(episode, (it * 7).days)
        }
        // Significant gap between episodes
        val newEpisodes = (1..3).map {
            episodeWithTime(episode, oldEpisodes.lastUploadDate() + 365.days + (it * 7).days)
        }

        val episodes = oldEpisodes + newEpisodes

        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 7
    }

    @Test
    fun `returns interval of 7 days when multiple episodes in 1 day`() {
        val episodes = (1..10).map {
            episodeWithTime(episode, 10.hours)
        }
        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 7
    }

    @Test
    fun `returns interval of 7 days when multiple episodes in 2 days`() {
        val episodes = (1..2).map {
            episodeWithTime(episode, 1.days)
        } +
            (1..5).map {
                episodeWithTime(episode, 2.days)
            }
        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 7
    }

    @Test
    fun `returns interval of 1 day when episodes are released every 1 day`() {
        val episodes = (1..20).map {
            episodeWithTime(episode, it.days)
        }
        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 1
    }

    @Test
    fun `returns interval of 1 day when delta is less than 1 day`() {
        val episodes = (1..20).map {
            episodeWithTime(episode, (15 * it).hours)
        }
        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 1
    }

    @Test
    fun `returns interval of 2 days when episodes are released every 2 days`() {
        val episodes = (1..20).map {
            episodeWithTime(episode, (2 * it).days)
        }
        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 2
    }

    @Test
    fun `returns interval with floored value when interval is decimal`() {
        val episodesWithUploadDate = (1..5).map {
            episodeWithTime(episode, (25 * it).hours)
        }
        fetchInterval.calculateInterval(episodesWithUploadDate, testZoneId) shouldBe 1

        val episodesWithoutUploadDate = episodesWithUploadDate.map {
            it.copy(dateUpload = 0L)
        }
        fetchInterval.calculateInterval(episodesWithoutUploadDate, testZoneId) shouldBe 1
    }

    @Test
    fun `returns interval of 1 day when episodes are released just below every 2 days`() {
        val episodes = (1..20).map {
            episodeWithTime(episode, (43 * it).hours)
        }
        fetchInterval.calculateInterval(episodes, testZoneId) shouldBe 1
    }

    @Test
    fun `custom interval counts from the check, not from the last new episode`() = runTest {
        // Last new episode 2 days ago: counting from it put the next check a day past today's window
        val anime = Anime.create().copy(
            fetchInterval = -1,
            lastUpdate = testTime.minusDays(2).toEpochSecond() * 1000,
        )

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe testTime.plusDays(1).toEpochSecond() * 1000
    }

    @Test
    fun `daily custom interval moves nextUpdate forward when it is inside the window`() = runTest {
        val anime = Anime.create().copy(
            fetchInterval = -1,
            nextUpdate = testTime.toEpochSecond() * 1000,
        )

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe testTime.plusDays(1).toEpochSecond() * 1000
    }

    @Test
    fun `automatic interval keeps nextUpdate when it is inside the window`() = runTest {
        val anime = Anime.create().copy(
            fetchInterval = 3,
            nextUpdate = testTime.toEpochSecond() * 1000,
        )
        coEvery { getEpisodesByAnimeId.await(any()) } returns emptyList()

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe anime.nextUpdate
    }

    @Test
    fun `setting a custom interval makes the anime due today`() {
        val anime = Anime.create().copy(nextUpdate = testTime.plusDays(5).toEpochSecond() * 1000)

        val update = fetchInterval.customInterval(anime, days = 3, dateTime = testTime.plusHours(15))

        update.fetchInterval shouldBe -3
        update.nextUpdate shouldBe testTime.toEpochSecond() * 1000
    }

    @Test
    fun `automatic interval waits for a future airing time`() = runTest {
        val airingAt = testTime.plusDays(2).plusHours(12)
        val anime = animeAiringAt(airingAt, fetchInterval = 3, nextUpdate = testTime.toEpochSecond() * 1000)
        coEvery { getEpisodesByAnimeId.await(any()) } returns emptyList()

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe airingAt.toEpochSecond() * 1000
    }

    @Test
    fun `automatic interval ignores an airing time that already passed`() = runTest {
        val anime = animeAiringAt(
            testTime.minusDays(1),
            fetchInterval = 3,
            nextUpdate = testTime.toEpochSecond() * 1000,
        )
        coEvery { getEpisodesByAnimeId.await(any()) } returns emptyList()

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe anime.nextUpdate
    }

    @Test
    fun `automatic interval ignores the airing time when the setting is off`() = runTest {
        every { useTrackerAiringTime.get() } returns false
        val anime = animeAiringAt(
            testTime.plusDays(2),
            fetchInterval = 3,
            nextUpdate = testTime.toEpochSecond() * 1000,
        )
        coEvery { getEpisodesByAnimeId.await(any()) } returns emptyList()

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe anime.nextUpdate
    }

    @Test
    fun `custom interval ignores the airing time`() = runTest {
        val anime = animeAiringAt(testTime.plusDays(10), fetchInterval = -3, nextUpdate = 0L)
        coEvery { getEpisodesByAnimeId.await(any()) } returns emptyList()

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe testTime.plusDays(3).toEpochSecond() * 1000
    }

    @Test
    fun `anime without an airing time keeps the estimate`() = runTest {
        val anime = Anime.create().copy(fetchInterval = 3, nextUpdate = testTime.toEpochSecond() * 1000)
        anime.nextEpisodeAiringAt shouldBe 0L
        coEvery { getEpisodesByAnimeId.await(any()) } returns emptyList()

        val update = fetchInterval.toAnimeUpdate(anime, testTime, fetchInterval.getWindow(testTime))

        update.nextUpdate shouldBe anime.nextUpdate
    }

    // The airing time lives in the viewer flags, in seconds, shifted past the episode number.
    private fun animeAiringAt(airingAt: ZonedDateTime, fetchInterval: Int, nextUpdate: Long) =
        Anime.create().copy(
            fetchInterval = fetchInterval,
            nextUpdate = nextUpdate,
            viewerFlags = airingAt.toEpochSecond() shl 24,
        )

    private fun episodeWithTime(episode: Episode, duration: Duration): Episode {
        val newTime = testTime.plus(duration.toJavaDuration()).toEpochSecond() * 1000
        return episode.copy(dateFetch = newTime, dateUpload = newTime)
    }

    private fun List<Episode>.lastUploadDate() =
        last().dateUpload.toDuration(DurationUnit.MILLISECONDS)
}
