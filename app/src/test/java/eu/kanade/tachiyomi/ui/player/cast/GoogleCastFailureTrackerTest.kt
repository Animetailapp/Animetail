package eu.kanade.tachiyomi.ui.player.cast

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GoogleCastFailureTrackerTest {

    private val tracker = GoogleCastFailureTracker()

    private fun play(itemId: Int, positionMs: Long, nowMs: Long, rate: Double = 1.0) =
        tracker.onStatus(itemId, playing = true, positionMs, DURATION_MS, rate, nowMs)

    private fun load(itemId: Int, nowMs: Long) =
        tracker.onStatus(itemId, playing = false, positionMs = 0L, durationMs = 0L, rate = 1.0, nowMs = nowMs)

    @Test
    fun `a video skipped before it played is the one that failed`() {
        load(1, nowMs = 0)
        load(2, nowMs = 1_000)

        tracker.onError(nowMs = 1_100) shouldBe GoogleCastFailureTracker.Failure(1, null)
    }

    @Test
    fun `a video that fails midway is found after the receiver moved on`() {
        play(1, positionMs = 1_200_000, nowMs = 0)
        load(2, nowMs = 100_000)

        tracker.onError(nowMs = 100_500) shouldBe GoogleCastFailureTracker.Failure(1, 1_300_000)
    }

    @Test
    fun `an error that arrives long after the receiver moved on is still about the video it left`() {
        play(1, positionMs = 1_200_000, nowMs = 0)
        load(2, nowMs = 100_000)
        play(2, positionMs = 0, nowMs = 103_000)

        tracker.onError(nowMs = 120_000) shouldBe GoogleCastFailureTracker.Failure(1, 1_300_000)
    }

    @Test
    fun `a late error is about the video it left while the next one loads`() {
        play(1, positionMs = 1_200_000, nowMs = 0)
        load(2, nowMs = 100_000)

        tracker.onError(nowMs = 112_000) shouldBe GoogleCastFailureTracker.Failure(1, 1_300_000)
    }

    @Test
    fun `an error after the next video stopped is about that one`() {
        play(1, positionMs = 1_200_000, nowMs = 0)
        play(2, positionMs = 0, nowMs = 100_000)
        tracker.onStatus(2, playing = false, 20_000, DURATION_MS, rate = 1.0, nowMs = 120_000)

        tracker.onError(nowMs = 121_000) shouldBe GoogleCastFailureTracker.Failure(2, 20_000)
    }

    @Test
    fun `an error once the next video has played for a while is about that one`() {
        play(1, positionMs = 1_200_000, nowMs = 0)
        play(2, positionMs = 0, nowMs = 100_000)

        tracker.onError(nowMs = 400_000) shouldBe GoogleCastFailureTracker.Failure(2, 300_000)
    }

    @Test
    fun `a video that fails midway is found before the receiver moves on`() {
        play(1, positionMs = 600_000, nowMs = 0, rate = 2.0)

        tracker.onError(nowMs = 10_000) shouldBe GoogleCastFailureTracker.Failure(1, 620_000)
    }

    @Test
    fun `after a finished video the error belongs to the next one`() {
        play(1, positionMs = DURATION_MS - 20_000, nowMs = 0)
        load(2, nowMs = 20_000)

        tracker.onError(nowMs = 20_500) shouldBe GoogleCastFailureTracker.Failure(2, null)
    }

    @Test
    fun `a video left by the user did not fail`() {
        play(1, positionMs = 600_000, nowMs = 0)
        tracker.onJump(nowMs = 5_000)
        load(2, nowMs = 5_500)

        tracker.onError(nowMs = 6_000) shouldBe GoogleCastFailureTracker.Failure(2, null)
    }

    @Test
    fun `an error at the end of a video is ignored`() {
        play(1, positionMs = DURATION_MS - 2_000, nowMs = 0)

        tracker.onError(nowMs = 1_000) shouldBe null
    }

    @Test
    fun `a video is resumed again only after it moved forward`() {
        tracker.shouldResume(GoogleCastFailureTracker.Failure(1, 600_000)) shouldBe true
        tracker.shouldResume(GoogleCastFailureTracker.Failure(1, 605_000)) shouldBe false
        tracker.shouldResume(GoogleCastFailureTracker.Failure(1, 900_000)) shouldBe true
        tracker.shouldResume(GoogleCastFailureTracker.Failure(2, null)) shouldBe false
    }

    private companion object {
        const val DURATION_MS = 1_420_000L
    }
}
