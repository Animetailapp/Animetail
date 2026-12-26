package mihon.feature.upcoming.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.domain.calendar.startOfWeek

/**
 * What the [UpcomingCalendarPanel] shows. It lives in the screen so the list next to the panel can collapse it.
 *
 * @property weekOffset weeks between the week being shown and the one containing today.
 * @property expanded whether the month grid is shown instead of the week strip.
 */
class CalendarPanelState(weekOffset: Int = 0, expanded: Boolean = false) {

    var weekOffset by mutableIntStateOf(weekOffset)
    var expanded by mutableStateOf(expanded)

    /** Switches to the week strip showing the week of [date]. */
    fun showWeekOf(date: LocalDate, today: LocalDate, firstDayOfWeek: DayOfWeek) {
        val weeks = today.startOfWeek(firstDayOfWeek).daysUntil(date.startOfWeek(firstDayOfWeek)) / DAYS_PER_WEEK
        weekOffset = weeks
        expanded = false
    }

    companion object {
        val Saver: Saver<CalendarPanelState, Any> = listSaver(
            save = { listOf(it.weekOffset, it.expanded) },
            restore = { CalendarPanelState(it[0] as Int, it[1] as Boolean) },
        )
    }
}

@Composable
fun rememberCalendarPanelState(): CalendarPanelState =
    rememberSaveable(saver = CalendarPanelState.Saver) { CalendarPanelState() }

/** Folds the month grid back into the week strip as soon as the user scrolls [listState]. */
@Composable
fun CollapseOnScroll(listState: LazyListState, panelState: CalendarPanelState) {
    LaunchedEffect(listState, panelState) {
        snapshotFlow { listState.isScrollInProgress }
            .filter { it && panelState.expanded }
            .collect { panelState.expanded = false }
    }
}
