package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HosterStateTest {

    @Test
    fun `a list with a loading hoster is loading`() {
        assertTrue(listOf(HosterState.Error("A"), HosterState.Loading("B")).anyLoading())
    }

    @Test
    fun `a list without loading hosters is not loading`() {
        val states = listOf(
            HosterState.Idle("A"),
            HosterState.Error("B"),
            HosterState.Ready("C", emptyList(), emptyList()),
        )
        assertFalse(states.anyLoading())
    }

    @Test
    fun `failed and empty hosters can be reloaded`() {
        assertTrue(HosterState.Error("A").canReload)
        assertTrue(HosterState.Ready("B", emptyList(), emptyList()).canReload)
        assertFalse(HosterState.Loading("C").canReload)
    }
}
