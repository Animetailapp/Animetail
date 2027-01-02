package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HistoryItemNameTest {

    @Test
    fun `names that only repeat the number are hidden`() {
        listOf("Episode 9", "Episodio 9", "Ep. 9", "Capítulo 9", "Cap 9", "Chapter 9", "9", "9.0").forEach {
            assertNull(historyEntry(number = 9.0, itemName = it).distinctItemName(), it)
        }
    }

    @Test
    fun `a real name loses the number in front of it`() {
        listOf("Episode 9 - The Return", "Ep. 9: The Return", "9 - The Return", "Capítulo 9. The Return").forEach {
            assertEquals("The Return", historyEntry(number = 9.0, itemName = it).distinctItemName(), it)
        }
    }

    @Test
    fun `a name that starts with a number of its own is kept`() {
        listOf("9 Lives", "9:30 PM", "9.5 - Extra").forEach {
            assertEquals(it, historyEntry(number = 9.0, itemName = it).distinctItemName())
        }
    }

    @Test
    fun `a name with another number is kept`() {
        assertEquals("Episode 10", historyEntry(number = 9.0, itemName = "Episode 10").distinctItemName())
    }

    @Test
    fun `blank names and names equal to the title are hidden`() {
        assertNull(historyEntry(itemName = "  ").distinctItemName())
        assertNull(historyEntry(title = "Frieren", itemName = "frieren").distinctItemName())
    }

    @Test
    fun `unnumbered items keep their name`() {
        assertEquals("Special", historyEntry(number = -1.0, itemName = "Special").distinctItemName())
    }
}
