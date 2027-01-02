package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HistoryEpisodeListTest {

    private fun rowOf(vararg viewedAt: Long) = HistoryRow(
        viewedAt.mapIndexed { index, time -> historyEntry(historyId = index + 1L, viewedAt = time) },
    )

    @Test
    fun `episodes are listed newest first`() {
        val episodes = rowOf(200, 300, 100).visibleEpisodes(expanded = true)

        assertEquals(listOf(2L, 1L, 3L), episodes.shown.map { it.historyId })
    }

    @Test
    fun `a collapsed row keeps the three most recent`() {
        val episodes = rowOf(500, 400, 300, 200, 100).visibleEpisodes(expanded = false)

        assertEquals(listOf(1L, 2L, 3L), episodes.shown.map { it.historyId })
        assertEquals(2, episodes.hiddenCount)
        assertTrue(episodes.isToggleable)
    }

    @Test
    fun `an expanded row shows everything and can collapse again`() {
        val episodes = rowOf(500, 400, 300, 200).visibleEpisodes(expanded = true)

        assertEquals(4, episodes.shown.size)
        assertEquals(0, episodes.hiddenCount)
        assertTrue(episodes.isToggleable)
    }

    @Test
    fun `short rows have no toggle`() {
        val episodes = rowOf(300, 200, 100).visibleEpisodes(expanded = false)

        assertEquals(3, episodes.shown.size)
        assertFalse(episodes.isToggleable)
    }
}
