package eu.kanade.presentation.history.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.history.progressLabel
import eu.kanade.tachiyomi.util.lang.toTimestampString
import java.time.format.DateTimeFormatter
import java.util.Date

private const val SEPARATOR = " · "

/** Time the entry was opened at, formatted with the user's time format. */
@Composable
fun rememberViewedTime(entry: HistoryEntry, timeFormatter: DateTimeFormatter): String {
    return remember(entry.viewedAt, timeFormatter) { Date(entry.viewedAt).toTimestampString(timeFormatter) }
}

/** Joins the non-empty parts of a supporting line: "Ep. 5 · 22:07 · 12 min left". */
fun supportingLine(vararg parts: String?): String = parts.filterNotNull().joinToString(SEPARATOR)

@Composable
fun HistoryMedia.progressText(entry: HistoryEntry): String? = entry.progress?.let { progressLabel(it) }
