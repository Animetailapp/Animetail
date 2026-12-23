package mihon.feature.upcoming

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UpcomingListTest {

    private data class Release(val title: String, val date: LocalDate)

    private fun build(vararg releases: Release, firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY) =
        buildUpcomingList(releases.toList(), Release::date, firstDayOfWeek)

    @Test
    fun `empty releases produce an empty list`() {
        val list = build()

        assertTrue(list.items.isEmpty())
        assertTrue(list.events.isEmpty())
        assertTrue(list.headerIndexes.isEmpty())
    }

    @Test
    fun `releases on one day share a week and a day header`() {
        val first = Release("A", LocalDate(2026, 12, 18))
        val second = Release("B", LocalDate(2026, 12, 18))

        val list = build(first, second)

        assertEquals(
            listOf(
                UpcomingUiModel.WeekHeader(LocalDate(2026, 12, 14), LocalDate(2026, 12, 20)),
                UpcomingUiModel.DayHeader(LocalDate(2026, 12, 18), 2),
                UpcomingUiModel.Item(first, first.date),
                UpcomingUiModel.Item(second, second.date),
            ),
            list.items,
        )
    }

    @Test
    fun `a new week starts a new week header`() {
        val saturday = Release("A", LocalDate(2026, 12, 19))
        val nextMonday = Release("B", LocalDate(2026, 12, 21))

        val list = build(saturday, nextMonday)

        val weekHeaders = list.items.filterIsInstance<UpcomingUiModel.WeekHeader>()
        assertEquals(listOf(LocalDate(2026, 12, 14), LocalDate(2026, 12, 21)), weekHeaders.map { it.weekStart })
    }

    @Test
    fun `first day of the week moves the week boundary`() {
        val sunday = Release("A", LocalDate(2026, 12, 20))

        val mondayWeek = build(sunday, firstDayOfWeek = DayOfWeek.MONDAY)
        val sundayWeek = build(sunday, firstDayOfWeek = DayOfWeek.SUNDAY)

        assertEquals(LocalDate(2026, 12, 14), (mondayWeek.items.first() as UpcomingUiModel.WeekHeader).weekStart)
        assertEquals(LocalDate(2026, 12, 20), (sundayWeek.items.first() as UpcomingUiModel.WeekHeader).weekStart)
    }

    @Test
    fun `unsorted releases are ordered by date`() {
        val later = Release("Later", LocalDate(2026, 12, 25))
        val sooner = Release("Sooner", LocalDate(2026, 12, 15))

        val list = build(later, sooner)

        val dates = list.items.filterIsInstance<UpcomingUiModel.DayHeader>().map { it.date }
        assertEquals(listOf(sooner.date, later.date), dates)
    }

    @Test
    fun `events and header indexes point at each day`() {
        val monday = Release("A", LocalDate(2026, 12, 14))
        val tuesday = Release("B", LocalDate(2026, 12, 15))
        val tuesdayAgain = Release("C", LocalDate(2026, 12, 15))

        val list = build(monday, tuesday, tuesdayAgain)

        assertEquals(mapOf(monday.date to 1, tuesday.date to 2), list.events)
        assertEquals(mapOf(monday.date to 1, tuesday.date to 3), list.headerIndexes)
        list.headerIndexes.forEach { (date, index) ->
            assertEquals(date, (list.items[index] as UpcomingUiModel.DayHeader).date)
        }
    }
}
