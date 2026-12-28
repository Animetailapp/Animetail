package eu.kanade.tachiyomi.ui.player.utils

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.items.episode.model.Episode

class ResumePositionTest {

    private val duration = 1_440_000L

    private fun episode(seen: Boolean, position: Long, total: Long = duration) =
        Episode.create().copy(seen = seen, lastSecondSeen = position, totalSeconds = total)

    @Test
    fun `an episode watched to its end starts over`() {
        episode(seen = true, position = duration).resumePositionMs(keepSeenPosition = true) shouldBe 0L
        episode(seen = true, position = duration - 1_000).resumePositionMs(keepSeenPosition = true) shouldBe 0L
    }

    @Test
    fun `a seen episode left before its end keeps its position when asked to`() {
        val left = episode(seen = true, position = duration - 60_000)

        left.resumePositionMs(keepSeenPosition = true) shouldBe duration - 60_000
        left.resumePositionMs(keepSeenPosition = false) shouldBe 0L
    }

    @Test
    fun `an unseen episode resumes wherever it was left`() {
        episode(seen = false, position = 47_000).resumePositionMs(keepSeenPosition = false) shouldBe 47_000L
        episode(seen = false, position = duration - 1_000).resumePositionMs(keepSeenPosition = false) shouldBe
            duration - 1_000
    }

    @Test
    fun `a seen episode without a known duration keeps its position`() {
        episode(seen = true, position = 47_000, total = 0).resumePositionMs(keepSeenPosition = true) shouldBe 47_000L
    }
}
