package eu.kanade.domain.history

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HistoryDayLabelTest {

    private val today = LocalDate(2026, 12, 21)

    @Test
    fun `today and yesterday are named relatively`() {
        assertEquals(HistoryDayLabel.Today, today.historyDayLabel(today))
        assertEquals(HistoryDayLabel.Yesterday, LocalDate(2026, 12, 20).historyDayLabel(today))
    }

    @Test
    fun `the rest of the last week is named by weekday`() {
        assertEquals(HistoryDayLabel.Weekday(DayOfWeek.TUESDAY), LocalDate(2026, 12, 15).historyDayLabel(today))
    }

    @Test
    fun `older days show the year only when it differs`() {
        assertEquals(HistoryDayLabel.Date(showYear = false), LocalDate(2026, 12, 14).historyDayLabel(today))
        assertEquals(HistoryDayLabel.Date(showYear = true), LocalDate(2025, 12, 31).historyDayLabel(today))
    }

    @Test
    fun `a date after today counts as today`() {
        assertEquals(HistoryDayLabel.Today, LocalDate(2026, 12, 22).historyDayLabel(today))
    }
}
