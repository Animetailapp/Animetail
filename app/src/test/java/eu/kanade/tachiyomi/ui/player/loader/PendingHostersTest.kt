package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PendingHostersTest {

    private val pending = PendingHosters()

    private fun episodeHosters(vararg names: String) = names.map {
        Hoster(hosterUrl = "https://$it.example/e/1", hosterName = it)
    }

    @Test
    fun `a claim is granted once per index`() {
        val hosters = episodeHosters("Voe", "Byse")
        pending.reset(hosters, listOf(0, 1))

        assertTrue(pending.claim(hosters, 1))
        assertFalse(pending.claim(hosters, 1))
        assertEquals(listOf(0), pending.indicesFor(hosters))
    }

    @Test
    fun `an extraction launched for a previous episode cannot claim the new episode's index`() {
        val episodeA = episodeHosters("Voe", "Byse")
        val episodeB = episodeHosters("Mega", "Voe")
        pending.reset(episodeA, listOf(0, 1))
        // The coroutine for episode A captured its list but has not started yet.
        pending.reset(episodeB, listOf(0, 1))

        assertFalse(pending.claim(episodeA, 0))
        assertEquals(listOf(0, 1), pending.indicesFor(episodeB))
        assertTrue(pending.claim(episodeB, 0))
    }

    @Test
    fun `claims are refused while the list is being replaced`() {
        val episodeA = episodeHosters("Voe")
        pending.reset(episodeA, listOf(0))
        pending.clear()

        assertFalse(pending.claim(episodeA, 0))
        assertNull(pending.firstFor(episodeA))
    }

    @Test
    fun `the first pending index is the lowest one`() {
        val hosters = episodeHosters("Voe", "Byse", "Mega")
        pending.reset(hosters, listOf(2, 1))

        assertEquals(1, pending.firstFor(hosters))
        pending.remove(1)
        assertEquals(2, pending.firstFor(hosters))
    }
}
