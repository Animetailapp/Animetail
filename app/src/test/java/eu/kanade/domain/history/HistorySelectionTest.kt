package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HistorySelectionTest {

    @Test
    fun `toggling a partly selected title selects all of it first`() {
        assertEquals(setOf(1L, 2L, 3L), setOf(1L).toggled(listOf(1, 2, 3)))
        assertEquals(setOf(4L), setOf(1L, 2L, 4L).toggled(listOf(1, 2)))
    }

    @Test
    fun `a selection plays each title from its first episode to its last`() {
        val entries = listOf(
            historyEntry(historyId = 1, titleId = 1, number = 3.0),
            historyEntry(historyId = 2, titleId = 2, number = 5.0),
            historyEntry(historyId = 3, titleId = 1, number = 2.0),
        )

        assertEquals(listOf(3L, 1L, 2L), entries.inPlaybackOrder().map { it.historyId })
    }

    @Test
    fun `an episode opened on two days plays once`() {
        val entry = historyEntry(historyId = 1)

        assertEquals(1, listOf(entry, entry.copy(historyId = 2)).inPlaybackOrder().size)
    }

    @Test
    fun `entries that left the history are not selected anymore`() {
        val content = HistoryContent.from(listOf(historyEntry(historyId = 1)))

        assertEquals(listOf(1L), content.selectedEntries(setOf(1, 2)).map { it.historyId })
    }

    @Test
    fun `a row is only removed past more than half of its width`() {
        assertFalse(swipeRemoves(distance = 150f, rowWidth = 1000))
        assertFalse(swipeRemoves(distance = 550f, rowWidth = 1000))
        assertTrue(swipeRemoves(distance = 600f, rowWidth = 1000))
        assertFalse(swipeRemoves(distance = 0f, rowWidth = 0))
    }
}
