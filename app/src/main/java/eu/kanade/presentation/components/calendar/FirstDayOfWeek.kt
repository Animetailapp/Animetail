package eu.kanade.presentation.components.calendar

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.toKotlinDayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale

/** The first day of the week for [locale], as calendars and week headers draw it. */
fun firstDayOfWeekOf(locale: Locale): DayOfWeek = WeekFields.of(locale).firstDayOfWeek.toKotlinDayOfWeek()
