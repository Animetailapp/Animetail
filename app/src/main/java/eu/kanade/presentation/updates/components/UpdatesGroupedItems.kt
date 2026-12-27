package eu.kanade.presentation.updates.components

import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.DayLabelStyle
import eu.kanade.presentation.components.calendar.CalendarDayHeader
import eu.kanade.presentation.components.calendar.CalendarWeekHeader
import eu.kanade.presentation.components.dayLabelText
import eu.kanade.presentation.components.weekLabelText
import eu.kanade.presentation.components.weekRangeText
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import mihon.domain.calendar.DateGroupEntry
import mihon.domain.calendar.UpdateCardSlot
import mihon.domain.calendar.dayLabel
import mihon.domain.calendar.updateCardSlots
import mihon.domain.calendar.weekLabel

/** Rows of the same day almost touch, so they read as one block. */
internal val CompactRowSpacing = 2.dp
private val BlockCorner = 16.dp
private val InnerCorner = 4.dp

/**
 * Adds the week headers, day headers and updates of a grouped list. The grid has `2 * columns` cells per
 * row; headers take all of them and each update as many as its [UpdateCardSlot] says.
 *
 * @param itemKey stable list key of one update.
 * @param itemContent draws one entry, with all of its updates of the day, as the card of the given slot.
 */
internal fun <T> LazyGridScope.updatesGroupedItems(
    entries: List<DateGroupEntry<T>>,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    columns: Int,
    heroBesideWideCards: Boolean,
    itemKey: (T) -> Any,
    itemContent: @Composable LazyGridItemScope.(item: DateGroupEntry.Item<T>, slot: UpdateCardSlot) -> Unit,
) {
    val slots = updateCardSlots(entries)
    groupedItems(
        entries = entries,
        today = today,
        firstDayOfWeek = firstDayOfWeek,
        itemKey = itemKey,
        itemSpan = { index -> checkNotNull(slots[index]).span(columns, heroBesideWideCards) },
        itemContentType = { slots[it] },
    ) { index, group -> itemContent(group, checkNotNull(slots[index])) }
}

/**
 * Adds the week headers, day headers and updates of a grouped list as rows, for a grid of [columns] cells per row.
 * With a single column, the rows of a day are drawn as one block with rounded ends.
 *
 * @param itemKey stable list key of one update.
 * @param itemContent draws one entry, with all of its updates of the day, in the given shape.
 */
internal fun <T> LazyGridScope.updatesCompactItems(
    entries: List<DateGroupEntry<T>>,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    columns: Int,
    itemKey: (T) -> Any,
    itemContent: @Composable LazyGridItemScope.(item: DateGroupEntry.Item<T>, shape: Shape) -> Unit,
) {
    groupedItems(
        entries = entries,
        today = today,
        firstDayOfWeek = firstDayOfWeek,
        itemKey = itemKey,
        itemSpan = { 1 },
        itemContentType = { "compact" },
    ) { index, group ->
        val isFirst = columns > 1 || entries.getOrNull(index - 1) !is DateGroupEntry.Item
        val isLast = columns > 1 || entries.getOrNull(index + 1) !is DateGroupEntry.Item
        itemContent(group, compactRowShape(isFirst, isLast))
    }
}

internal fun compactRowShape(isFirst: Boolean, isLast: Boolean): Shape {
    val top = if (isFirst) BlockCorner else InnerCorner
    val bottom = if (isLast) BlockCorner else InnerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

private fun <T> LazyGridScope.groupedItems(
    entries: List<DateGroupEntry<T>>,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    itemKey: (T) -> Any,
    itemSpan: (index: Int) -> Int,
    itemContentType: (index: Int) -> Any?,
    itemContent: @Composable LazyGridItemScope.(index: Int, item: DateGroupEntry.Item<T>) -> Unit,
) {
    itemsIndexed(
        items = entries,
        key = { _, entry ->
            when (entry) {
                is DateGroupEntry.WeekHeader -> "updates-week-${entry.weekStart}"
                is DateGroupEntry.DayHeader -> "updates-day-${entry.date}"
                is DateGroupEntry.Item -> "updates-item-${itemKey(entry.newest)}"
            }
        },
        span = { index, entry ->
            GridItemSpan(if (entry is DateGroupEntry.Item) itemSpan(index) else maxLineSpan)
        },
        contentType = { index, entry ->
            when (entry) {
                is DateGroupEntry.WeekHeader -> "week"
                is DateGroupEntry.DayHeader -> "day"
                is DateGroupEntry.Item -> "item-${itemContentType(index)}"
            }
        },
    ) { index, entry ->
        when (entry) {
            is DateGroupEntry.WeekHeader -> CalendarWeekHeader(
                title = weekLabelText(weekLabel(entry.weekStart, today, firstDayOfWeek)),
                range = weekRangeText(entry.weekStart, entry.weekEnd),
                modifier = Modifier.animateItem(),
            )

            is DateGroupEntry.DayHeader -> CalendarDayHeader(
                title = dayLabelText(dayLabel(entry.date, today), DayLabelStyle.Full),
                count = entry.count,
                modifier = Modifier.animateItem(),
            )

            is DateGroupEntry.Item -> itemContent(index, entry)
        }
    }
}
