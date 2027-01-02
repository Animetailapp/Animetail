package mihon.domain.calendar

import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UpdateCardSlotTest {

    private val monday = LocalDate(2026, 12, 14)
    private val week = DateGroupEntry.WeekHeader(monday, LocalDate(2026, 12, 20))

    private fun day(date: LocalDate, items: Int): List<DateGroupEntry<Int>> =
        listOf(DateGroupEntry.DayHeader(date, items)) + List(items) { DateGroupEntry.Item(listOf(it)) }

    @Test
    fun `a day with many entries is hero, two wide cards, then tiles`() {
        val slots = updateCardSlots(listOf(week) + day(monday, 6))

        assertEquals(
            listOf(
                null,
                null,
                UpdateCardSlot.HERO,
                UpdateCardSlot.WIDE,
                UpdateCardSlot.WIDE,
                UpdateCardSlot.TILE,
                UpdateCardSlot.TILE,
                UpdateCardSlot.TILE,
            ),
            slots,
        )
    }

    @Test
    fun `a day of two shows two wide cards side by side`() {
        val slots = updateCardSlots(listOf(week) + day(monday, 2))

        assertEquals(listOf(UpdateCardSlot.WIDE, UpdateCardSlot.WIDE), slots.filterNotNull())
    }

    @Test
    fun `three entries are a hero and two wide cards`() {
        val slots = updateCardSlots(listOf(week) + day(monday, 3))

        assertEquals(listOf(UpdateCardSlot.HERO, UpdateCardSlot.WIDE, UpdateCardSlot.WIDE), slots.filterNotNull())
    }

    @Test
    fun `a single entry is only the hero`() {
        assertEquals(listOf(UpdateCardSlot.LONE_HERO), updateCardSlots(listOf(week) + day(monday, 1)).filterNotNull())
    }

    @Test
    fun `every day starts over`() {
        val entries = listOf(week) + day(monday.plusDays(1), 3) + day(monday, 3)

        val slots = updateCardSlots(entries).filterNotNull()

        assertEquals(List(2) { listOf(UpdateCardSlot.HERO, UpdateCardSlot.WIDE, UpdateCardSlot.WIDE) }.flatten(), slots)
    }

    @Test
    fun `spans fill a row of two wide cards or of tiles`() {
        val columns = 3

        assertEquals(6, UpdateCardSlot.HERO.span(columns))
        assertEquals(6, 2 * UpdateCardSlot.WIDE.span(columns))
        assertEquals(6, columns * UpdateCardSlot.TILE.span(columns))
    }

    private fun LocalDate.plusDays(days: Int) = LocalDate.fromEpochDays(toEpochDays() + days)

    @Test
    fun `hero takes half a row beside the wide cards on wide screens`() {
        assertEquals(3, UpdateCardSlot.HERO.span(columns = 3, heroBesideWideCards = true))
        assertEquals(6, UpdateCardSlot.LONE_HERO.span(columns = 3, heroBesideWideCards = true))
    }
}
