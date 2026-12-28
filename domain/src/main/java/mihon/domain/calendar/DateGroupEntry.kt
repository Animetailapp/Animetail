package mihon.domain.calendar

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** A row of a list grouped by week and day: a header or one of the grouped items. */
sealed interface DateGroupEntry<out T> {
    data class WeekHeader(val weekStart: LocalDate, val weekEnd: LocalDate) : DateGroupEntry<Nothing>
    data class DayHeader(val date: LocalDate, val count: Int) : DateGroupEntry<Nothing>

    /**
     * The [items] of one entry (anime or manga) fetched on the same day, newest first. More than one
     * means a group.
     */
    data class Item<T>(val items: List<T>) : DateGroupEntry<T> {
        val newest: T get() = items.first()
        val older: List<T> get() = items.drop(1)
        val isGroup: Boolean get() = items.size > 1
    }
}

/**
 * Inserts a week header and a day header before each run of [items] that share a day, keeping the order
 * it came in (so a newest-first list stays newest-first). Items of one day that are not adjacent get a
 * header each. Within a day, items with the same [entryOf] collapse into one [DateGroupEntry.Item],
 * placed where the entry's first (newest) item was; the day header counts every item, not every entry.
 */
fun <T> groupByDay(
    items: List<T>,
    dateOf: (T) -> LocalDate,
    entryOf: (T) -> Any,
    firstDayOfWeek: DayOfWeek,
): List<DateGroupEntry<T>> {
    val entries = mutableListOf<DateGroupEntry<T>>()
    var currentWeek: LocalDate? = null
    var index = 0
    while (index < items.size) {
        val date = dateOf(items[index])
        val day = items.subList(index, items.size).takeWhile { dateOf(it) == date }

        val weekStart = date.startOfWeek(firstDayOfWeek)
        if (weekStart != currentWeek) {
            entries += DateGroupEntry.WeekHeader(weekStart, weekStart.plus(DatePeriod(days = DAYS_PER_WEEK - 1)))
            currentWeek = weekStart
        }
        entries += DateGroupEntry.DayHeader(date, day.size)
        day.groupBy(entryOf).values.mapTo(entries) { DateGroupEntry.Item(it) }
        index += day.size
    }
    return entries
}

/**
 * The items of a grouped list in the order they are drawn: day by day, each entry's items together.
 * Differs from the order the list was grouped from when a day interleaves several entries.
 */
fun <T> List<DateGroupEntry<T>>.itemsInDisplayOrder(): List<T> {
    return filterIsInstance<DateGroupEntry.Item<T>>().flatMap { it.items }
}
