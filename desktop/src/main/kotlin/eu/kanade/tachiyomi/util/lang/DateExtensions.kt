package eu.kanade.tachiyomi.util.lang

import android.content.Context
import com.animetail.desktop.i18n.LocaleManager
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toInstant
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import kotlin.math.absoluteValue
import kotlin.time.Clock
import kotlin.time.Instant

fun LocalDateTime.toDateTimestampString(dateTimeFormatter: DateTimeFormatter): String {
    return dateTimeFormatter.format(this.toJavaLocalDateTime())
}

fun Date.toTimestampString(timeFormatter: DateTimeFormatter): String {
    return timeFormatter.format(toInstant().atZone(ZoneId.systemDefault()))
}

fun Instant.toTimestampString(timeFormatter: DateTimeFormatter): String {
    return timeFormatter.format(toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime())
}

fun Long.convertEpochMillisZone(
    from: TimeZone,
    to: TimeZone,
): Long {
    return Instant.fromEpochMilliseconds(this)
        .toLocalDateTime(from)
        .toInstant(to)
        .toEpochMilliseconds()
}

fun Long.toLocalDate(): LocalDate {
    return Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.currentSystemDefault()).date
}

fun Long.toJavaLocalDate(): java.time.LocalDate {
    return this.toLocalDate().toJavaLocalDate()
}

fun LocalDate.toRelativeString(
    @Suppress("UNUSED_PARAMETER") context: Context,
    relative: Boolean = true,
    dateFormat: DateTimeFormatter,
): String {
    if (!relative) {
        return dateFormat.format(this.toJavaLocalDate())
    }
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val difference = this.daysUntil(today)
    return when {
        difference < -7 -> dateFormat.format(this.toJavaLocalDate())

        difference < 0 -> LocaleManager.currentStrings.value.plural(
            "upcoming_relative_time",
            difference.absoluteValue,
            difference.absoluteValue,
        )

        difference < 1 -> LocaleManager.trOrDefault("relative_time_today", "Today")

        difference < 7 -> LocaleManager.currentStrings.value.plural(
            "relative_time",
            difference,
            difference,
        )

        else -> dateFormat.format(this.toJavaLocalDate())
    }
}

fun LocalDateTime.toRelativeString(
    @Suppress("UNUSED_PARAMETER") context: Context,
    relative: Boolean = true,
    dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT),
): String {
    if (!relative) {
        return dateFormat.format(this.toJavaLocalDateTime())
    }
    val timeZone = TimeZone.currentSystemDefault()
    val now = Clock.System.now().toLocalDateTime(timeZone)
    val difference = Clock.System.now() - this.toInstant(timeZone)
    val timeDifference = difference.inWholeDays
    val dateDifference = this.date.daysUntil(now.date)
    return when {
        timeDifference < -7 -> dateFormat.format(this.toJavaLocalDateTime())

        timeDifference < 0 -> LocaleManager.currentStrings.value.plural(
            "upcoming_relative_time",
            dateDifference.absoluteValue,
            dateDifference.absoluteValue,
        )

        timeDifference < 1 -> {
            val hourDifference = difference.inWholeHours
            when {
                hourDifference < 0 -> LocaleManager.currentStrings.value.plural(
                    "upcoming_relative_time_hours",
                    hourDifference.toInt().absoluteValue,
                    hourDifference.toInt().absoluteValue,
                )

                hourDifference < 1 -> {
                    val minuteDifference = difference.inWholeMinutes
                    when {
                        minuteDifference < 0 -> LocaleManager.currentStrings.value.plural(
                            "upcoming_relative_time_minutes",
                            minuteDifference.toInt().absoluteValue,
                            minuteDifference.toInt().absoluteValue,
                        )

                        minuteDifference == 0L -> LocaleManager.trOrDefault("relative_time_now", "Now")

                        else -> LocaleManager.currentStrings.value.plural(
                            "relative_time_minutes",
                            minuteDifference.toInt(),
                            minuteDifference.toInt(),
                        )
                    }
                }

                else -> LocaleManager.currentStrings.value.plural(
                    "relative_time_hours",
                    hourDifference.toInt(),
                    hourDifference.toInt(),
                )
            }
        }

        timeDifference < 7 -> LocaleManager.currentStrings.value.plural(
            "relative_time",
            dateDifference,
            dateDifference,
        )

        else -> dateFormat.format(this.toJavaLocalDateTime())
    }
}
