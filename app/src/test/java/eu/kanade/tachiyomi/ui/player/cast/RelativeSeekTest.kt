package eu.kanade.tachiyomi.ui.player.cast

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class RelativeSeekTest {

    private val durationMs = 1_420_000L

    @Test
    fun `jumping moves by the offset`() {
        relativeSeekTarget(600_000L, 30_000L, durationMs) shouldBe 630_000L
        relativeSeekTarget(600_000L, -10_000L, durationMs) shouldBe 590_000L
    }

    @Test
    fun `jumping forward stops before the end`() {
        relativeSeekTarget(durationMs - 33_000L, 30_000L, durationMs) shouldBe durationMs - 5_000L
        relativeSeekTarget(durationMs - 10_000L, 30_000L, durationMs) shouldBe durationMs - 5_000L
    }

    @Test
    fun `jumping forward in the last seconds never goes back`() {
        relativeSeekTarget(durationMs - 2_000L, 30_000L, durationMs) shouldBe durationMs - 2_000L
    }

    @Test
    fun `jumping back stops at the start`() {
        relativeSeekTarget(4_000L, -10_000L, durationMs) shouldBe 0L
    }

    @Test
    fun `an unknown duration does not limit the jump`() {
        relativeSeekTarget(600_000L, 30_000L, 0L) shouldBe 630_000L
    }
}
