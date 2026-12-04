package eu.kanade.tachiyomi.data.download.anime

import android.content.Context
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.download.FakeSharedPreferences
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadIssue.Outcome
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

class AnimeDownloadIssueLogTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val preferences = FakeSharedPreferences()
    private val context = mockk<Context> {
        every { getSharedPreferences("download_issues_anime", any()) } returns preferences
    }
    private val source = mockk<AnimeHttpSource> { every { name } returns "Test source" }
    private val anime = Anime.create().copy(id = 1, ogTitle = "Show")

    private fun log() = AnimeDownloadIssueLog(context, json)

    private fun download(episode: String) =
        AnimeDownload(source, anime, Episode.create().copy(id = 1, animeId = anime.id, name = episode))

    private fun AnimeDownloadIssueLog.add(episode: String, outcome: Outcome = Outcome.FAILED) =
        add(download(episode), AnimeDownload.Failure("HTTP error 404", listOf("Server A - 720p")), outcome)

    @Test
    fun `keeps the newest issue first`() {
        val log = log()
        log.add("Episode 1", Outcome.NEXT_VIDEO)
        log.add("Episode 1", Outcome.FAILED)
        log.add("Episode 2")

        log.issues.value.map { it.episodeName to it.outcome } shouldBe listOf(
            "Episode 2" to Outcome.FAILED,
            "Episode 1" to Outcome.FAILED,
            "Episode 1" to Outcome.NEXT_VIDEO,
        )
    }

    @Test
    fun `drops the oldest issues past the cap`() {
        val log = log()
        repeat(AnimeDownloadIssueLog.MAX_ISSUES + 5) { log.add("Episode $it") }

        val episodes = log.issues.value.map { it.episodeName }
        episodes.size shouldBe AnimeDownloadIssueLog.MAX_ISSUES
        episodes.first() shouldBe "Episode ${AnimeDownloadIssueLog.MAX_ISSUES + 4}"
        episodes.last() shouldBe "Episode 5"
        // The stored list is capped too, not only the one shown
        log().issues.value.size shouldBe AnimeDownloadIssueLog.MAX_ISSUES
    }

    @Test
    fun `issues survive a restart with the failure the queue showed`() {
        val failure = AnimeDownload.Failure(
            "Server returned 403 Forbidden",
            listOf("Server A - 1080p", "Server B - 720p"),
        )
        val first = log()
        first.add(download("Episode 3"), failure, Outcome.FAILED)
        first.add("Episode 4", Outcome.RETRIED)

        val restarted = log()

        restarted.issues.value shouldBe first.issues.value
        restarted.issues.value.last().let {
            it.animeId shouldBe 1
            it.animeTitle shouldBe "Show"
            it.sourceName shouldBe "Test source"
            it.failure shouldBe failure
        }
    }

    @Test
    fun `clear empties the stored issues too`() {
        val log = log()
        log.add("Episode 1")

        log.clear()

        log.issues.value.shouldBeEmpty()
        log().issues.value.shouldBeEmpty()
    }

    @Test
    fun `an unreadable stored log starts empty and is replaced by the next issue`() {
        preferences.edit().putString("issues", """[{"time":1,"outcome":"UNKNOWN"}]""").commit()

        val log = log()
        log.issues.value.shouldBeEmpty()

        log.add("Episode 1")
        log().issues.value.map { it.episodeName } shouldBe listOf("Episode 1")
    }
}
