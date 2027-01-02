package eu.kanade.tachiyomi.ui.player.cast

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CastTimeTest {

    @Test
    fun `hours are only shown when there are any`() {
        formatCastTime(65.0) shouldBe "1:05"
        formatCastTime(3_725.0) shouldBe "1:02:05"
    }

    @Test
    fun `the elapsed and the remaining time add up to the length`() {
        formatCastTime(600.9) shouldBe "10:00"
        remainingCastTime(600.9, 1_420.2) shouldBe "-13:40"
        totalCastTime(1_420.2) shouldBe "23:40"
    }

    @Test
    fun `a position past the end leaves nothing`() {
        remainingCastTime(1_421.0, 1_420.0) shouldBe "-0:00"
    }

    @Test
    fun `an unknown length has no total nor remaining time`() {
        totalCastTime(0.0) shouldBe "--:--"
        remainingCastTime(12.0, 0.0) shouldBe "--:--"
    }
}
