package eu.kanade.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

@Composable
fun relativeDateText(
    epochMillis: Long,
    relativeTime: Boolean = true,
    dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT),
): String {
    val date = remember(epochMillis) {
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    return relativeDateText(
        date = date,
        relativeTime = relativeTime,
        dateFormat = dateFormat,
    )
}

@Composable
fun relativeDateText(
    date: LocalDate,
    relativeTime: Boolean = true,
    dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT),
): String {
    if (!relativeTime) return date.format(dateFormat)
    val today = LocalDate.now()
    val diff = ChronoUnit.DAYS.between(date, today)
    return when {
        diff == 0L -> stringRes("relative_time_today", "Today")
        diff in 1L..6L -> pluralRes("relative_time", diff.toInt(), diff.toInt())
        else -> date.format(dateFormat)
    }
}
