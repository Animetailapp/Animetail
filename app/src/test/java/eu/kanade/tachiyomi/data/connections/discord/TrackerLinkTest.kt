package eu.kanade.tachiyomi.data.connections.discord

import eu.kanade.tachiyomi.data.track.TrackerManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TrackerLinkTest {

    @Test
    fun `the path stored by Simkl becomes a link to its site`() {
        assertEquals("https://simkl.com/anime/2526390", publicTrackerUrl(TrackerManager.SIMKL, "/anime/2526390"))
    }

    @Test
    fun `a complete address is kept`() {
        val url = "https://anilist.co/anime/1"

        assertEquals(url, publicTrackerUrl(TrackerManager.ANILIST, url))
    }

    @Test
    fun `an address that can't be opened gives no link`() {
        assertNull(publicTrackerUrl(TrackerManager.ANILIST, ""))
        assertNull(publicTrackerUrl(TrackerManager.ANILIST, "/anime/1"))
    }
}
