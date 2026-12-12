package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HosterStateWriterTest {

    private val hosterList = MutableStateFlow<List<Hoster>>(emptyList())
    private val hosterState = MutableStateFlow<List<HosterState>>(emptyList())
    private val writer = HosterStateWriter(hosterList, hosterState)

    private fun episodeHosters(vararg names: String) = names.map {
        Hoster(hosterUrl = "https://$it.example/e/1", hosterName = it)
    }

    private fun show(hosters: List<Hoster>) {
        hosterList.value = hosters
        hosterState.value = hosters.map { HosterState.Idle(it.hosterName) }
    }

    @Test
    fun `writes for the current list are applied`() {
        val episode = episodeHosters("Voe", "Byse")
        show(episode)

        assertTrue(writer.updateAt(episode, 1, HosterState.Loading("Byse")))
        assertEquals(listOf(HosterState.Idle("Voe"), HosterState.Loading("Byse")), hosterState.value)
    }

    @Test
    fun `a claimed extraction of the previous episode cannot mark the new episode's hoster as loading`() {
        val episodeA = episodeHosters("Voe", "Byse")
        val episodeB = episodeHosters("Voe", "Byse")
        show(episodeA)
        show(episodeB)

        assertFalse(writer.updateAt(episodeA, 0, HosterState.Loading("Voe")))
        assertEquals(episodeB.map { HosterState.Idle(it.hosterName) }, hosterState.value)
    }

    @Test
    fun `a finished extraction of the previous episode is dropped`() {
        val episodeA = episodeHosters("Voe")
        val episodeB = episodeHosters("Voe")
        show(episodeA)
        writer.updateAt(episodeA, 0, HosterState.Loading("Voe"))
        show(episodeB)

        assertFalse(writer.updateAt(episodeA, 0, HosterState.Error("Voe")))
        assertEquals(listOf(HosterState.Idle("Voe")), hosterState.value)
    }

    @Test
    fun `cancelling the previous episode's job leaves the new episode's states alone`() {
        val episodeA = episodeHosters("Voe", "Byse")
        val episodeB = episodeHosters("Mega")
        show(episodeA)
        show(episodeB)
        writer.updateAt(episodeB, 0, HosterState.Loading("Mega"))

        assertFalse(writer.replace(episodeA, episodeA.map { HosterState.Idle(it.hosterName) }))
        assertEquals(listOf(HosterState.Loading("Mega")), hosterState.value)
    }

    @Test
    fun `a reload queued before the episode changed sees that its list is stale`() {
        val episodeA = episodeHosters("Voe")
        val episodeB = episodeHosters("Voe")
        show(episodeA)
        assertTrue(writer.isCurrent(episodeA))
        show(episodeB)

        assertFalse(writer.isCurrent(episodeA))
        assertTrue(writer.isCurrent(episodeB))
    }

    @Test
    fun `an index outside the current states is ignored`() {
        val episode = episodeHosters("Voe")
        show(episode)

        writer.updateAt(episode, 3, HosterState.Loading("Voe"))
        assertEquals(listOf(HosterState.Idle("Voe")), hosterState.value)
    }
}
