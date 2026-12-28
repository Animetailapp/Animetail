package mihon.domain.calendar

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DateGroupsTest {

    private data class Update(val title: String, val date: LocalDate, val entry: String = title)

    private fun group(vararg updates: Update) = groupByDay(
        updates.toList(),
        Update::date,
        Update::entry,
        DayOfWeek.MONDAY,
    )

    @Test
    fun `no items produce no entries`() {
        assertTrue(group().isEmpty())
    }

    @Test
    fun `items keep the incoming newest first order`() {
        val newest = Update("A", LocalDate(2026, 12, 18))
        val oldest = Update("B", LocalDate(2026, 12, 16))

        assertEquals(
            listOf(
                DateGroupEntry.WeekHeader(LocalDate(2026, 12, 14), LocalDate(2026, 12, 20)),
                DateGroupEntry.DayHeader(newest.date, 1),
                DateGroupEntry.Item(listOf(newest)),
                DateGroupEntry.DayHeader(oldest.date, 1),
                DateGroupEntry.Item(listOf(oldest)),
            ),
            group(newest, oldest),
        )
    }

    @Test
    fun `a new week header appears when the week changes`() {
        val thisWeek = Update("A", LocalDate(2026, 12, 15))
        val lastWeek = Update("B", LocalDate(2026, 12, 13))

        val weekHeaders = group(thisWeek, lastWeek).filterIsInstance<DateGroupEntry.WeekHeader>()

        assertEquals(
            listOf(
                DateGroupEntry.WeekHeader(LocalDate(2026, 12, 14), LocalDate(2026, 12, 20)),
                DateGroupEntry.WeekHeader(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)),
            ),
            weekHeaders,
        )
    }

    @Test
    fun `a day header counts the items of its day`() {
        val dayHeaders = group(
            Update("A", LocalDate(2026, 12, 18)),
            Update("B", LocalDate(2026, 12, 18)),
            Update("C", LocalDate(2026, 12, 17)),
        ).filterIsInstance<DateGroupEntry.DayHeader>()

        assertEquals(listOf(2, 1), dayHeaders.map { it.count })
    }

    @Test
    fun `items of one entry on a day collapse into a group`() {
        val day = LocalDate(2026, 12, 18)
        val newestChapter = Update("A-3", day, entry = "A")
        val other = Update("B-1", day, entry = "B")
        val olderChapter = Update("A-2", day, entry = "A")

        val items = group(newestChapter, other, olderChapter).filterIsInstance<DateGroupEntry.Item<Update>>()

        assertEquals(
            listOf(
                DateGroupEntry.Item(listOf(newestChapter, olderChapter)),
                DateGroupEntry.Item(listOf(other)),
            ),
            items,
        )
        assertTrue(items[0].isGroup)
        assertEquals(newestChapter, items[0].newest)
        assertEquals(listOf(olderChapter), items[0].older)
    }

    @Test
    fun `a day header counts the items of a group`() {
        val day = LocalDate(2026, 12, 18)

        val dayHeader = group(Update("A-2", day, entry = "A"), Update("A-1", day, entry = "A"))
            .filterIsInstance<DateGroupEntry.DayHeader>()
            .single()

        assertEquals(2, dayHeader.count)
    }

    @Test
    fun `the same entry on two days is not grouped across days`() {
        val items = group(
            Update("A-2", LocalDate(2026, 12, 18), entry = "A"),
            Update("A-1", LocalDate(2026, 12, 17), entry = "A"),
        ).filterIsInstance<DateGroupEntry.Item<Update>>()

        assertEquals(listOf(1, 1), items.map { it.items.size })
    }

    @Test
    fun `display order keeps each entry's items together within a day`() {
        val day = LocalDate(2026, 12, 18)
        val first = Update("A1", day, entry = "A")
        val other = Update("B1", day, entry = "B")
        val second = Update("A2", day, entry = "A")

        assertEquals(
            listOf(first, second, other),
            group(first, other, second).itemsInDisplayOrder(),
        )
    }
}
