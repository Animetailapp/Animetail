package mihon.feature.upcoming.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.calendar.firstDayOfWeekOf
import eu.kanade.presentation.components.calendar.rememberToday
import eu.kanade.presentation.components.monthYearText
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plus
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth
import mihon.domain.calendar.DAYS_PER_WEEK
import mihon.domain.calendar.weekDays
import mihon.feature.upcoming.components.calendar.MonthGrid
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ExpandLess
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The calendar of the upcoming screen: a week strip that expands into the month grid.
 *
 * @param state week and month view state, hoisted so the screen can collapse the month.
 * @param onClickDay called with the tapped day; a day tapped in the month grid also folds back to its week.
 */
@Composable
fun UpcomingCalendarPanel(
    state: CalendarPanelState,
    selectedYearMonth: YearMonth,
    events: Map<LocalDate, Int>,
    setSelectedYearMonth: (YearMonth) -> Unit,
    onClickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = rememberToday()
    val firstDayOfWeek = firstDayOfWeekOf(LocalLocale.current.platformLocale)
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    val selectDay: (LocalDate) -> Unit = {
        selectedDay = it
        if (state.expanded) state.showWeekOf(it, today, firstDayOfWeek)
        onClickDay(it)
    }
    val weekDays = remember(today, state.weekOffset, firstDayOfWeek) {
        today.plus(DatePeriod(days = state.weekOffset * DAYS_PER_WEEK)).weekDays(firstDayOfWeek)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            AnimatedContent(
                targetState = state.expanded,
                transitionSpec = { (fadeIn() togetherWith fadeOut()).using(SizeTransform(clip = true)) },
                label = "Week or month",
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
            ) { showMonth ->
                if (showMonth) {
                    MonthView(
                        selectedYearMonth = selectedYearMonth,
                        today = today,
                        selectedDay = selectedDay,
                        events = events,
                        setSelectedYearMonth = setSelectedYearMonth,
                        onClickDay = selectDay,
                        onShowWeek = { state.expanded = false },
                    )
                } else {
                    WeekStrip(
                        weekDays = weekDays,
                        today = today,
                        selectedDay = selectedDay,
                        events = events,
                        onPreviousWeek = { state.weekOffset-- },
                        onNextWeek = { state.weekOffset++ },
                        onShowMonth = {
                            setSelectedYearMonth(weekDays[DAYS_PER_WEEK / 2].yearMonth)
                            state.expanded = true
                        },
                        onClickDay = selectDay,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthView(
    selectedYearMonth: YearMonth,
    today: LocalDate,
    selectedDay: LocalDate?,
    events: Map<LocalDate, Int>,
    setSelectedYearMonth: (YearMonth) -> Unit,
    onClickDay: (LocalDate) -> Unit,
    onShowWeek: () -> Unit,
) {
    Column {
        CalendarPanelHeader(
            title = monthYearText(selectedYearMonth.firstDay),
            previousDescription = stringResource(MR.strings.upcoming_calendar_prev),
            nextDescription = stringResource(MR.strings.upcoming_calendar_next),
            toggleIcon = MaterialSymbols.Rounded.ExpandLess,
            toggleDescription = stringResource(TLMR.strings.upcoming_show_week),
            onPrevious = { setSelectedYearMonth(selectedYearMonth.minusMonth()) },
            onNext = { setSelectedYearMonth(selectedYearMonth.plusMonth()) },
            onToggle = onShowWeek,
        )
        MonthGrid(
            selectedYearMonth = selectedYearMonth,
            today = today,
            selectedDay = selectedDay,
            events = events,
            onClickDay = onClickDay,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}
