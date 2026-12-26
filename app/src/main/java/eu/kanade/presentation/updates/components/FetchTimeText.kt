package eu.kanade.presentation.updates.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalTime
import mihon.domain.calendar.FetchTimeLabel
import mihon.domain.calendar.fetchTimeLabel
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The current time, refreshed every minute so relative labels do not go stale on screen. */
@Composable
fun rememberNow(): Instant {
    var now by remember { mutableStateOf(Clock.System.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1.minutes)
            now = Clock.System.now()
        }
    }
    return now
}

/** Text of the pill that says when an update fetched at [fetchedAtMillis] was found. */
@Composable
fun fetchTimeText(fetchedAtMillis: Long, now: Instant): String {
    return when (val label = fetchTimeLabel(fetchedAtMillis, now, TimeZone.currentSystemDefault())) {
        FetchTimeLabel.JustNow -> stringResource(TLMR.strings.updates_time_now)

        is FetchTimeLabel.MinutesAgo -> stringResource(TLMR.strings.updates_time_minutes_ago, label.minutes)

        is FetchTimeLabel.HoursAgo -> stringResource(TLMR.strings.updates_time_hours_ago, label.hours)

        is FetchTimeLabel.TimeOfDay -> remember(label) {
            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(label.time.toJavaLocalTime())
        }
    }
}
