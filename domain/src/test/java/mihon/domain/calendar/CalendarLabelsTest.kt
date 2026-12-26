package mihon.domain.calendar

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CalendarLabelsTest {

    // A Friday.
    private val today = LocalDate(2026, 12, 18)

    @Test
    fun `nearby days are named and the rest keep their date`() {
        assertEquals(DayLabel.Today, dayLabel(today, today))
        assertEquals(DayLabel.Tomorrow, dayLabel(LocalDate(2026, 12, 19), today))
        assertEquals(DayLabel.Yesterday, dayLabel(LocalDate(2026, 12, 17), today))
        assertEquals(DayLabel.OnDate(LocalDate(2026, 12, 20)), dayLabel(LocalDate(2026, 12, 20), today))
    }

    @Test
    fun `weeks follow the locale's first day`() {
        val sunday = LocalDate(2026, 12, 20)

        assertEquals(WeekLabel.ThisWeek, weekLabel(sunday, today, DayOfWeek.MONDAY))
        assertEquals(WeekLabel.NextWeek, weekLabel(sunday, today, DayOfWeek.SUNDAY))
    }

    @Test
    fun `weeks further away are named by their first day`() {
        assertEquals(WeekLabel.LastWeek, weekLabel(LocalDate(2026, 12, 8), today, DayOfWeek.MONDAY))
        assertEquals(
            WeekLabel.StartingOn(LocalDate(2026, 12, 28)),
            weekLabel(LocalDate(2027, 1, 2), today, DayOfWeek.MONDAY),
        )
        assertEquals(
            WeekLabel.StartingOn(LocalDate(2026, 11, 30)),
            weekLabel(LocalDate(2026, 12, 3), today, DayOfWeek.MONDAY),
        )
    }

    @Test
    fun `week days start on the first day of the week`() {
        val days = today.weekDays(DayOfWeek.MONDAY)

        assertEquals(LocalDate(2026, 12, 14), days.first())
        assertEquals(LocalDate(2026, 12, 20), days.last())
    }
}
