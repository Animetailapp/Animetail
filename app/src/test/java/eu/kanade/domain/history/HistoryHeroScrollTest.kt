package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HistoryHeroScrollTest {

    @Test
    fun `progress follows how much of the hero scrolled away`() {
        assertEquals(0f, heroScrollProgress(firstVisibleIndex = 0, firstVisibleOffset = 0, heroHeight = 400))
        assertEquals(0.25f, heroScrollProgress(firstVisibleIndex = 0, firstVisibleOffset = 100, heroHeight = 400))
    }

    @Test
    fun `progress is complete once a later item is first`() {
        assertEquals(1f, heroScrollProgress(firstVisibleIndex = 2, firstVisibleOffset = 30, heroHeight = 400))
    }

    @Test
    fun `an unmeasured hero counts as untouched`() {
        assertEquals(0f, heroScrollProgress(firstVisibleIndex = 0, firstVisibleOffset = 50, heroHeight = 0))
    }

    @Test
    fun `bar fills in over the last stretch of the hero`() {
        assertEquals(0f, heroBarOpacity(0.5f))
        assertEquals(0.5f, heroBarOpacity(0.85f), 0.001f)
        assertEquals(1f, heroBarOpacity(1f))
    }

    @Test
    fun `tabs follow the hero bottom and then stay pinned`() {
        assertEquals(400f, heroTabsDrop(heroHeight = 400, scrolled = 0))
        assertEquals(150f, heroTabsDrop(heroHeight = 400, scrolled = 250))
        assertEquals(0f, heroTabsDrop(heroHeight = 400, scrolled = 400))
        assertEquals(0f, heroTabsDrop(heroHeight = 0, scrolled = 0))
    }

    @Test
    fun `bar opacity blends towards the page being swiped in`() {
        val opacities = listOf(0f, 1f)

        assertEquals(0f, pagerBlend(0, 0f, 2, opacities::get))
        assertEquals(0.25f, pagerBlend(0, 0.25f, 2, opacities::get))
        assertEquals(0.75f, pagerBlend(1, -0.25f, 2, opacities::get))
    }

    @Test
    fun `bar opacity ignores a swipe past the last page`() {
        assertEquals(1f, pagerBlend(1, 0.3f, 2, listOf(0f, 1f)::get))
    }

    @Test
    fun `page distance follows the pager offset`() {
        assertEquals(0f, pageDistance(page = 1, currentPage = 1, offsetFraction = 0f))
        assertEquals(-0.75f, pageDistance(page = 1, currentPage = 0, offsetFraction = 0.25f))
    }

    @Test
    fun `page art fades out as the page leaves`() {
        assertEquals(1f, pageArtAlpha(0f))
        assertEquals(0.25f, pageArtAlpha(-0.75f))
        assertEquals(0f, pageArtAlpha(1.5f))
    }
}
