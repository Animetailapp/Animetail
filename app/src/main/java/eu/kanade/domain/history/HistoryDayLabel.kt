package eu.kanade.domain.history

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

private const val DAYS_SHOWN_AS_WEEKDAY = 6

/** How a day header names its date. */
sealed interface HistoryDayLabel {
    data object Today : HistoryDayLabel

    data object Yesterday : HistoryDayLabel

    /** Within the last week: the weekday alone is unambiguous. */
    data class Weekday(val dayOfWeek: DayOfWeek) : HistoryDayLabel

    /** Older days are named by their date; the year only matters when it isn't the current one. */
    data class Date(val showYear: Boolean) : HistoryDayLabel
}

fun LocalDate.historyDayLabel(today: LocalDate): HistoryDayLabel {
    val daysAgo = daysUntil(today)
    return when {
        daysAgo <= 0 -> HistoryDayLabel.Today
        daysAgo == 1 -> HistoryDayLabel.Yesterday
        daysAgo <= DAYS_SHOWN_AS_WEEKDAY -> HistoryDayLabel.Weekday(dayOfWeek)
        else -> HistoryDayLabel.Date(showYear = year != today.year)
    }
}
