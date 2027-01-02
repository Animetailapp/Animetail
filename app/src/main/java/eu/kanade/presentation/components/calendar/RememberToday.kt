package eu.kanade.presentation.components.calendar

import androidx.compose.runtime.Composable
import eu.kanade.presentation.updates.components.rememberNow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** The current date, which moves on at midnight while the screen stays open. */
@Composable
fun rememberToday(): LocalDate {
    return rememberNow().toLocalDateTime(TimeZone.currentSystemDefault()).date
}
