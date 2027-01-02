package eu.kanade.presentation.components

import androidx.compose.ui.geometry.Offset
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChromeDragScrollTest {

    @Test
    fun `a drag waits for the touch slop`() {
        assertFalse(startsVerticalDrag(Offset(0f, 8f), slop = 16f))
        assertTrue(startsVerticalDrag(Offset(0f, 20f), slop = 16f))
    }

    @Test
    fun `a mostly horizontal swipe is left to the pager`() {
        assertFalse(startsVerticalDrag(Offset(40f, 20f), slop = 16f))
    }
}
