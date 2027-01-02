package eu.kanade.presentation.updates.components

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import kotlin.time.Instant

/**
 * Top bar subtitle of the updates screens, e.g. "5 min ago · 7 new".
 *
 * @param lastUpdated epoch millis of the last library update, 0 when it never ran.
 * @param newCount unseen entries in the tab; left out when 0.
 * @return null when the library was never updated, so no subtitle is shown.
 */
@Composable
fun updatesSubtitle(lastUpdated: Long, newCount: Int): String? {
    if (lastUpdated <= 0L) return null
    val updated = lastUpdatedText(lastUpdated, rememberNow())
    if (newCount <= 0) return updated
    return "$updated · ${pluralStringResource(TLMR.plurals.updates_subtitle_new, newCount, newCount)}"
}

/** Relative while it was today; otherwise day and time, since the time alone would not say which day. */
@Composable
private fun lastUpdatedText(lastUpdated: Long, now: Instant): String {
    val zone = TimeZone.currentSystemDefault()
    val today = now.toLocalDateTime(zone).date
    if (Instant.fromEpochMilliseconds(lastUpdated).toLocalDateTime(zone).date == today) {
        return fetchTimeText(lastUpdated, now)
    }
    val context = LocalContext.current
    return remember(lastUpdated, today) {
        DateUtils.getRelativeDateTimeString(
            context,
            lastUpdated,
            DateUtils.DAY_IN_MILLIS,
            DateUtils.WEEK_IN_MILLIS,
            0,
        ).toString()
    }
}
