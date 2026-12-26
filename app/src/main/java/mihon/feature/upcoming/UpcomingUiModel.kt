package mihon.feature.upcoming

import kotlinx.datetime.LocalDate

/** A row of the upcoming list: a week section, a day within it, or a release on that day. */
sealed interface UpcomingUiModel<out T> {
    data class WeekHeader(val weekStart: LocalDate, val weekEnd: LocalDate) : UpcomingUiModel<Nothing>
    data class DayHeader(val date: LocalDate, val count: Int) : UpcomingUiModel<Nothing>
    data class Item<T>(val value: T, val releaseDate: LocalDate) : UpcomingUiModel<T>
}
