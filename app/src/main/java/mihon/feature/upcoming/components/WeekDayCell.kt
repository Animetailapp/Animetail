package mihon.feature.upcoming.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

private val CellHeight = 64.dp

/**
 * One day of the [WeekStrip]: the day number over a line that says "today" or how many releases it has.
 * Only days with releases react to taps.
 *
 * @param isSelected draws an outline around the cell, for the day the user last tapped.
 */
@Composable
fun WeekDayCell(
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = date.day.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.content,
            )
            Text(
                text = indicatorText(isToday, releaseCount),
                style = MaterialTheme.typography.labelSmall,
                color = colors.content,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun indicatorText(isToday: Boolean, releaseCount: Int): String = when {
    isToday -> stringResource(MR.strings.relative_time_today)
    releaseCount > 0 -> "• $releaseCount"
    else -> " "
}
