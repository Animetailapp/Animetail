package eu.kanade.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import tachiyomi.i18n.MR
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

fun Duration.toDurationString(fallback: String): String = toComponents { days, hours, minutes, seconds, _ ->
    buildList(4) {
        if (days != 0L) {
            add(LocaleManager.trOrDefault(MR.strings.day_short.key, MR.strings.day_short.defaultValue, days))
        }
        if (hours != 0) {
            add(LocaleManager.trOrDefault(MR.strings.hour_short.key, MR.strings.hour_short.defaultValue, hours))
        }
        if (minutes != 0 && (days == 0L || hours == 0)) {
            add(LocaleManager.trOrDefault(MR.strings.minute_short.key, MR.strings.minute_short.defaultValue, minutes))
        }
        if (seconds != 0 && days == 0L && hours == 0) {
            add(LocaleManager.trOrDefault(MR.strings.seconds_short.key, MR.strings.seconds_short.defaultValue, seconds))
        }
    }.joinToString(" ").ifBlank { fallback }
}

@Composable
@ReadOnlyComposable
fun relativeTimeSpanString(epochMillis: Long): String {
    val strings = LocalStrings.current
    val now = System.currentTimeMillis()
    return when {
        epochMillis <= 0L -> strings.getOrDefault(
            MR.strings.relative_time_span_never.key,
            MR.strings.relative_time_span_never.defaultValue,
        )

        now - epochMillis < 1.minutes.inWholeMilliseconds -> strings.getOrDefault(
            MR.strings.updates_last_update_info_just_now.key,
            MR.strings.updates_last_update_info_just_now.defaultValue,
        )

        else -> strings.formatRelativeDateTime(timestampMillis = epochMillis, nowMillis = now)
    }
}
