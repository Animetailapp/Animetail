package mihon.feature.upcoming

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.domain.calendar.startOfWeek

/**
 * The rows of the upcoming screen plus what the calendar needs to point at them.
 *
 * @property events number of releases per day, for the calendar indicators.
 * @property headerIndexes position of each day's header in [items], for scrolling to a day.
 */
data class UpcomingList<T>(
    val items: List<UpcomingUiModel<T>> = emptyList(),
    val events: Map<LocalDate, Int> = emptyMap(),
    val headerIndexes: Map<LocalDate, Int> = emptyMap(),
)

/**
 * Groups [releases] by week and by day, inserting a header before each group.
 * Releases on the same day keep their relative order.
 */
fun <T> buildUpcomingList(
    releases: List<T>,
    releaseDate: (T) -> LocalDate,
    firstDayOfWeek: DayOfWeek,
): UpcomingList<T> {
    val items = mutableListOf<UpcomingUiModel<T>>()
    val events = mutableMapOf<LocalDate, Int>()
    val headerIndexes = mutableMapOf<LocalDate, Int>()

    val releasesByWeek = releases.sortedBy(releaseDate).groupBy { releaseDate(it).startOfWeek(firstDayOfWeek) }
    for ((weekStart, weekReleases) in releasesByWeek) {
        items += UpcomingUiModel.WeekHeader(weekStart, weekStart.plus(DatePeriod(days = DAYS_PER_WEEK - 1)))
        for ((date, dayReleases) in weekReleases.groupBy(releaseDate)) {
            headerIndexes[date] = items.size
            events[date] = dayReleases.size
            items += UpcomingUiModel.DayHeader(date, dayReleases.size)
            dayReleases.mapTo(items) { UpcomingUiModel.Item(it, date) }
        }
    }
    return UpcomingList(items, events, headerIndexes)
}
