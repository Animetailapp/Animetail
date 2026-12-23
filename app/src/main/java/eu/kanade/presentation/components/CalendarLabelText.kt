package eu.kanade.presentation.components

import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import mihon.domain.calendar.DayLabel
import mihon.domain.calendar.WeekLabel
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** How much of a date [dayLabelText] writes when the day has no name of its own. */
enum class DayLabelStyle(internal val skeleton: String) {
    /** "Saturday, Dec 20" */
    Full("EEEEdMMM"),

    /** "Sat, Dec 20" */
    Short("EEEdMMM"),
}

@Composable
fun dayLabelText(label: DayLabel, style: DayLabelStyle): String {
    return when (label) {
        DayLabel.Today -> stringResource(MR.strings.relative_time_today)
        DayLabel.Tomorrow -> stringResource(TLMR.strings.upcoming_tomorrow)
        DayLabel.Yesterday -> stringResource(TLMR.strings.upcoming_yesterday)
        is DayLabel.OnDate -> formatDate(label.date, style.skeleton, LocalLocale.current.platformLocale)
    }
}

@Composable
fun weekLabelText(label: WeekLabel): String {
    return when (label) {
        WeekLabel.ThisWeek -> stringResource(TLMR.strings.upcoming_this_week)

        WeekLabel.NextWeek -> stringResource(TLMR.strings.upcoming_next_week)

        WeekLabel.LastWeek -> stringResource(TLMR.strings.upcoming_last_week)

        is WeekLabel.StartingOn -> {
            val weekStart = formatDate(label.weekStart, "dMMM", LocalLocale.current.platformLocale)
            stringResource(TLMR.strings.upcoming_week_of, weekStart)
        }
    }
}

/** The days a week covers, e.g. "14 – 20 Dec", collapsing the month when both ends share it. */
@Composable
fun weekRangeText(start: LocalDate, end: LocalDate): String {
    val locale = LocalLocale.current.platformLocale
    val zone = TimeZone.currentSystemDefault()
    val interval = DateInterval(
        start.atStartOfDayIn(zone).toEpochMilliseconds(),
        end.atStartOfDayIn(zone).toEpochMilliseconds(),
    )
    return DateIntervalFormat.getInstance("MMMd", locale).format(interval)
}

/** A localized "Month Year" title, e.g. "December 2026". */
@Composable
fun monthYearText(date: LocalDate): String {
    val locale = LocalLocale.current.platformLocale
    return formatDate(date, "MMMMy", locale).replaceFirstChar { it.titlecase(locale) }
}

/** The weekday initial used in week and month grids. */
@Composable
fun weekdayInitialText(date: LocalDate): String {
    val locale = LocalLocale.current.platformLocale
    return date.dayOfWeek.toJavaDayOfWeek().getDisplayName(TextStyle.NARROW, locale)
}

@Composable
fun timeText(time: LocalTime): String {
    val locale = LocalLocale.current.platformLocale
    return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time.toJavaLocalTime())
}

private fun formatDate(date: LocalDate, skeleton: String, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return DateTimeFormatter.ofPattern(pattern, locale)
        .format(date.toJavaLocalDate())
        .replaceFirstChar { it.titlecase(locale) }
}
