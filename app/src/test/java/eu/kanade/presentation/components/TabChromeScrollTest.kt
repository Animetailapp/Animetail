package eu.kanade.presentation.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TabChromeScrollTest {

    @Test
    fun `short screens hide the whole chrome`() {
        assertEquals(TabChromeCollapse.All, tabChromeCollapse(screenHeightDp = 411))
        assertEquals(TabChromeCollapse.Toolbar, tabChromeCollapse(screenHeightDp = 915))
    }

    @Test
    fun `collapsible height leaves the status bar out`() {
        assertEquals(64f, collapsibleChromeHeight(TabChromeCollapse.Toolbar, 88f, 48f, 24f))
        assertEquals(112f, collapsibleChromeHeight(TabChromeCollapse.All, 88f, 48f, 24f))
    }

    @Test
    fun `scrolling down collapses and scrolling up brings it back`() {
        assertEquals(30f, collapsedChromeOffset(current = 10f, delta = -20f, max = 64f))
        assertEquals(0f, collapsedChromeOffset(current = 10f, delta = 20f, max = 64f))
    }

    @Test
    fun `offset stays within the collapsible height`() {
        assertEquals(64f, collapsedChromeOffset(current = 60f, delta = -50f, max = 64f))
        assertEquals(0f, collapsedChromeOffset(current = 5f, delta = -5f, max = 0f))
    }

    @Test
    fun `half hidden chrome settles to the nearest end`() {
        assertEquals(0f, settledChromeOffset(current = 20f, max = 64f))
        assertEquals(64f, settledChromeOffset(current = 40f, max = 64f))
    }

    @Test
    fun `toolbar row fades while sliding away`() {
        assertEquals(1f, toolbarRowAlpha(offset = 0f, toolbarRow = 64f))
        assertEquals(0.5f, toolbarRowAlpha(offset = 32f, toolbarRow = 64f))
        assertEquals(0f, toolbarRowAlpha(offset = 112f, toolbarRow = 64f))
    }

    @Test
    fun `chrome is over the art until its background is mostly opaque`() {
        assertTrue(isChromeOverArt(0.2f))
        assertFalse(isChromeOverArt(0.8f))
    }
}
