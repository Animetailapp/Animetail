package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HistoryBannerArtTest {

    @Test
    fun `a title with a background uses it as is`() {
        val entry = historyEntry(backdropData = "background")

        assertEquals(HistoryBannerArt.Backdrop("background"), entry.bannerArt)
    }

    @Test
    fun `a title without a background falls back to its blurred cover`() {
        assertEquals(HistoryBannerArt.BlurredCover("cover 1"), historyEntry().bannerArt)
    }
}
