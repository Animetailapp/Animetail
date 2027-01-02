package eu.kanade.presentation.history

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import eu.kanade.domain.history.HistoryDayLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Main line of a day header: "Today", "Yesterday", "Tuesday" or "14 Dec". */
@Composable
fun HistoryDayLabel.title(date: LocalDate): String = when (this) {
    HistoryDayLabel.Today -> stringResource(MR.strings.relative_time_today)
    HistoryDayLabel.Yesterday -> pluralStringResource(MR.plurals.relative_time, 1, 1)
    is HistoryDayLabel.Weekday -> formatDate(date, "EEEE").replaceFirstChar { it.titlecase() }
    is HistoryDayLabel.Date -> formatDate(date, if (showYear) "dMMMyyyy" else "dMMMM")
}

/** Second line of a day header, the part of the date the main line leaves out. */
@Composable
fun HistoryDayLabel.subtitle(date: LocalDate): String = when (this) {
    HistoryDayLabel.Today, HistoryDayLabel.Yesterday -> formatDate(date, "EEEEdMMM")
    is HistoryDayLabel.Weekday -> formatDate(date, "dMMM")
    is HistoryDayLabel.Date -> formatDate(date, "EEEE")
}

@Composable
private fun formatDate(date: LocalDate, skeleton: String): String {
    val locale = LocalLocale.current.platformLocale
    return remember(date, skeleton, locale) { date.format(skeleton, locale) }
}

private fun LocalDate.format(skeleton: String, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return DateTimeFormatter.ofPattern(pattern, locale).format(toJavaLocalDate())
}
