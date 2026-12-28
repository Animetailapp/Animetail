package mihon.feature.upcoming.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.DayLabelStyle
import eu.kanade.presentation.components.calendar.CalendarDayHeader
import eu.kanade.presentation.components.calendar.CalendarWeekHeader
import eu.kanade.presentation.components.dayLabelText
import eu.kanade.presentation.components.weekLabelText
import eu.kanade.presentation.components.weekRangeText
import eu.kanade.presentation.updates.components.DayPosition
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import mihon.domain.calendar.dayLabel
import mihon.domain.calendar.weekLabel
import mihon.feature.upcoming.UpcomingUiModel

/**
 * Adds the week headers, day headers and releases of an upcoming list.
 *
 * @param highlightedDay day whose header is flashed after jumping to it.
 * @param releaseKey stable list key of one release, unique within a day.
 * @param releaseContent draws one release.
 */
fun <T> LazyListScope.upcomingItems(
    items: List<UpcomingUiModel<T>>,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    releaseKey: (T) -> Any,
    highlightedDay: LocalDate? = null,
    releaseContent: @Composable (item: UpcomingUiModel.Item<T>, dayPosition: DayPosition) -> Unit,
) {
    itemsIndexed(
        items = items,
        key = { _, item ->
            when (item) {
                is UpcomingUiModel.WeekHeader -> "upcoming-week-${item.weekStart}"
                is UpcomingUiModel.DayHeader -> "upcoming-day-${item.date}"
                is UpcomingUiModel.Item -> "upcoming-item-${item.releaseDate}-${releaseKey(item.value)}"
            }
        },
        contentType = { _, item ->
            when (item) {
                is UpcomingUiModel.WeekHeader -> "week"
                is UpcomingUiModel.DayHeader -> "day"
                is UpcomingUiModel.Item -> "item"
            }
        },
    ) { index, item ->
        when (item) {
            is UpcomingUiModel.WeekHeader -> CalendarWeekHeader(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 24.dp, bottom = 8.dp),
                title = weekLabelText(weekLabel(item.weekStart, today, firstDayOfWeek)),
                range = weekRangeText(item.weekStart, item.weekEnd),
            )

            is UpcomingUiModel.DayHeader -> CalendarDayHeader(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 8.dp),
                title = dayLabelText(dayLabel(item.date, today), DayLabelStyle.Full),
                count = item.count,
                highlighted = item.date == highlightedDay,
            )

            is UpcomingUiModel.Item -> releaseContent(
                item,
                DayPosition(
                    isFirst = items.getOrNull(index - 1) !is UpcomingUiModel.Item,
                    isLast = items.getOrNull(index + 1) !is UpcomingUiModel.Item,
                ),
            )
        }
    }
}
