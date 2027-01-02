package mihon.domain.calendar

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** How a single day is named in date headers: a nearby day by name, any other by its date. */
sealed interface DayLabel {
    data object Today : DayLabel
    data object Tomorrow : DayLabel
    data object Yesterday : DayLabel
    data class OnDate(val date: LocalDate) : DayLabel
}

/** How a week is named in section headers, relative to the week that contains today. */
sealed interface WeekLabel {
    data object ThisWeek : WeekLabel
    data object NextWeek : WeekLabel
    data object LastWeek : WeekLabel
    data class StartingOn(val weekStart: LocalDate) : WeekLabel
}

fun dayLabel(date: LocalDate, today: LocalDate): DayLabel {
    return when (today.daysUntil(date)) {
        0 -> DayLabel.Today
        1 -> DayLabel.Tomorrow
        -1 -> DayLabel.Yesterday
        else -> DayLabel.OnDate(date)
    }
}

fun weekLabel(date: LocalDate, today: LocalDate, firstDayOfWeek: DayOfWeek): WeekLabel {
    val weekStart = date.startOfWeek(firstDayOfWeek)
    return when (today.startOfWeek(firstDayOfWeek).daysUntil(weekStart)) {
        0 -> WeekLabel.ThisWeek
        DAYS_PER_WEEK -> WeekLabel.NextWeek
        -DAYS_PER_WEEK -> WeekLabel.LastWeek
        else -> WeekLabel.StartingOn(weekStart)
    }
}

fun LocalDate.startOfWeek(firstDayOfWeek: DayOfWeek): LocalDate {
    val offset = (dayOfWeek.ordinal - firstDayOfWeek.ordinal + DAYS_PER_WEEK) % DAYS_PER_WEEK
    return minus(DatePeriod(days = offset))
}

/** The seven days of the week that contains this date. */
fun LocalDate.weekDays(firstDayOfWeek: DayOfWeek): List<LocalDate> {
    val start = startOfWeek(firstDayOfWeek)
    return List(DAYS_PER_WEEK) { start.plus(DatePeriod(days = it)) }
}

const val DAYS_PER_WEEK = 7
