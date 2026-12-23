package eu.kanade.tachiyomi.ui.player.cast

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CastPositionTest {

    private fun position(progressMs: Long, episodeId: Long = 1L) =
        CastPosition(episodeId, sourceId = 2L, progressMs = progressMs, durationMs = 1_440_000L, revision = 0L)

    @Test
    fun `a playing device is saved on every tick`() {
        position(60_000L).worthSavingAfter(position(60_000L), playing = true) shouldBe true
    }

    @Test
    fun `a paused device is saved once where it stopped`() {
        val paused = position(67_000L)

        paused.worthSavingAfter(position(60_000L), playing = false) shouldBe true
        paused.worthSavingAfter(paused, playing = false) shouldBe false
    }

    @Test
    fun `a paused device is saved when nothing was saved yet`() {
        position(67_000L).worthSavingAfter(null, playing = false) shouldBe true
    }

    @Test
    fun `a paused device on another episode is saved`() {
        position(60_000L, episodeId = 3L).worthSavingAfter(position(60_000L), playing = false) shouldBe true
    }

    @Test
    fun `a position within two save intervals of the end is near the end`() {
        position(1_420_000L).nearEnd shouldBe true
        position(1_419_999L).nearEnd shouldBe false
    }

    @Test
    fun `a position is saved once the interval has passed since the last save`() {
        val saved = position(50_000L)

        position(55_000L).saveDue(saved, lastSavedAtMs = 1_000L, nowMs = 10_999L) shouldBe false
        position(60_000L).saveDue(saved, lastSavedAtMs = 1_000L, nowMs = 11_000L) shouldBe true
    }

    @Test
    fun `the first position of an episode is saved right away`() {
        position(1_000L, episodeId = 3L).saveDue(position(50_000L), lastSavedAtMs = 1_000L, nowMs = 1_500L) shouldBe
            true
        position(1_000L).saveDue(null, lastSavedAtMs = 0L, nowMs = 1L) shouldBe true
    }
}
