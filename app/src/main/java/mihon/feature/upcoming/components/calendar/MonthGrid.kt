package mihon.feature.upcoming.components.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toJavaDayOfWeek
import mihon.feature.upcoming.components.CellGap
import mihon.feature.upcoming.components.WeekdayInitials
import mihon.feature.upcoming.components.dayCell
import mihon.feature.upcoming.components.dayCellColors
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.WeekFields

private val CellHeight = 48.dp
private val DotSize = 4.dp
private const val DAYS_OF_WEEK = 7
private const val GRID_ROWS = 6

/**
 * The days of [selectedYearMonth] as a fixed six-row grid, so the panel keeps its height from month to month.
 *
 * @param events number of releases per day.
 * @param selectedDay the day to outline.
 */
@Composable
fun MonthGrid(
    selectedYearMonth: YearMonth,
    today: LocalDate,
    selectedDay: LocalDate?,
    events: Map<LocalDate, Int>,
    onClickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val weekDays = remember(locale) {
        val firstDay = WeekFields.of(locale).firstDayOfWeek.value
        List(DAYS_OF_WEEK) { DayOfWeek.of((firstDay - 1 + it) % DAYS_OF_WEEK + 1) }
    }
    val leadingBlanks = weekDays.indexOf(selectedYearMonth.firstDay.dayOfWeek.toJavaDayOfWeek())
    val cells = remember(selectedYearMonth, leadingBlanks) {
        List(GRID_ROWS * DAYS_OF_WEEK) { index ->
            (index - leadingBlanks + 1)
                .takeIf { it in 1..selectedYearMonth.numberOfDays }
                ?.let { LocalDate(selectedYearMonth.year, selectedYearMonth.month, it) }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        WeekdayInitials(
            initials = weekDays.map { it.getDisplayName(TextStyle.NARROW, locale) },
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(CellGap)) {
            cells.chunked(DAYS_OF_WEEK).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(CellGap)) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(Modifier.weight(1f).height(CellHeight))
                        } else {
                            MonthDayCell(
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
    }
}

@Composable
private fun dotColor(isToday: Boolean): Color =
    if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

@Composable
private fun MonthDayCell(
    date: LocalDate,
    isToday: Boolean,
    isPast: Boolean,
    isSelected: Boolean,
    releaseCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = dayCellColors(isToday = isToday, isPast = isPast, releaseCount = releaseCount)
    Box(
        modifier = modifier
            .height(CellHeight)
            .dayCell(colors, isToday, isSelected, clickable = releaseCount > 0, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.day.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.content,
            )
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(DotSize)
                    .background(
                        color = if (releaseCount > 0) dotColor(isToday) else Color.Transparent,
                        shape = CircleShape,
                    ),
            )
        }
    }
}
