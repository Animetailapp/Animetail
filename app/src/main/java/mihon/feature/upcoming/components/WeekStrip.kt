package mihon.feature.upcoming.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.monthYearText
import eu.kanade.presentation.components.weekdayInitialText
import kotlinx.datetime.LocalDate
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.CalendarMonth
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * A single week of releases with its month title, week navigation and a button to switch to the full month.
 *
 * @param weekDays the seven days to show, in display order.
 * @param events number of releases per day.
 * @param selectedDay the day to outline, if it is in this week.
 */
@Composable
fun WeekStrip(
    weekDays: List<LocalDate>,
    today: LocalDate,
    selectedDay: LocalDate?,
    events: Map<LocalDate, Int>,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onShowMonth: () -> Unit,
    onClickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnPreviousWeek by rememberUpdatedState(onPreviousWeek)
    val currentOnNextWeek by rememberUpdatedState(onNextWeek)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .swipeBetweenWeeks(onPrevious = { currentOnPreviousWeek() }, onNext = { currentOnNextWeek() }),
    ) {
        CalendarPanelHeader(
            title = monthYearText(weekDays[DAYS_PER_WEEK / 2]),
            previousDescription = stringResource(TLMR.strings.upcoming_previous_week),
            nextDescription = stringResource(TLMR.strings.upcoming_next_week_action),
            toggleIcon = MaterialSymbols.Rounded.CalendarMonth,
            toggleDescription = stringResource(TLMR.strings.upcoming_show_month),
            onPrevious = onPreviousWeek,
            onNext = onNextWeek,
            onToggle = onShowMonth,
        )
        WeekdayInitials(
            initials = weekDays.map { weekdayInitialText(it) },
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        )
        AnimatedContent(
            targetState = weekDays,
            transitionSpec = {
                val forward = targetState.first() > initialState.first()
                (slideInHorizontally { if (forward) it else -it } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it else it } + fadeOut())
            },
            label = "weekStrip",
        ) { shownDays ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CellGap),
            ) {
                shownDays.forEach { date ->
                    WeekDayCell(
                        date = date,
                        isToday = date == today,
                        isPast = date < today,
                        isSelected = date == selectedDay,
                        releaseCount = events[date] ?: 0,
                        onClick = { onClickDay(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private val SwipeThreshold = 48.dp

/** Changes the week on a horizontal swipe past [SwipeThreshold], like flipping pages. */
private fun Modifier.swipeBetweenWeeks(onPrevious: () -> Unit, onNext: () -> Unit): Modifier =
    pointerInput(Unit) {
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                when {
                    dragged > SwipeThreshold.toPx() -> onPrevious()
                    dragged < -SwipeThreshold.toPx() -> onNext()
                }
            },
        ) { _, amount -> dragged += amount }
    }
