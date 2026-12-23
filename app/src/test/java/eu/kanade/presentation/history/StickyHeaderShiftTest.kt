package eu.kanade.presentation.history

import eu.kanade.presentation.history.components.timeline.stickyHeaderShift
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StickyHeaderShiftTest {

    @Test
    fun `header below the inset is not moved`() {
        stickyHeaderShift(topOnScreen = 400f, insetPx = 100f, nextHeaderTop = null, headerHeight = 60f) shouldBe 0f
    }

    @Test
    fun `header at the inset is not moved`() {
        stickyHeaderShift(topOnScreen = 100f, insetPx = 100f, nextHeaderTop = 900f, headerHeight = 60f) shouldBe 0f
    }

    @Test
    fun `header above the inset is pulled down to it`() {
        stickyHeaderShift(topOnScreen = 0f, insetPx = 100f, nextHeaderTop = null, headerHeight = 60f) shouldBe 100f
    }

    @Test
    fun `next header pushes the pinned one up`() {
        stickyHeaderShift(topOnScreen = 0f, insetPx = 100f, nextHeaderTop = 130f, headerHeight = 60f) shouldBe 70f
    }

    @Test
    fun `distant next header does not push`() {
        stickyHeaderShift(topOnScreen = 0f, insetPx = 100f, nextHeaderTop = 500f, headerHeight = 60f) shouldBe 100f
    }
}
