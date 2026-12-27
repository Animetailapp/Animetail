package mihon.feature.upcoming.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.timeText
import eu.kanade.presentation.updates.components.CompactRowCover
import eu.kanade.presentation.updates.components.CompactRowPadding
import eu.kanade.presentation.updates.components.CompactRowSpacing
import eu.kanade.presentation.updates.components.compactRowShape
import kotlinx.datetime.LocalTime

/** Where a release stands among those of its day, which are joined into one block. */
data class DayPosition(val isFirst: Boolean, val isLast: Boolean)

/**
 * A release as one short row, like the compact updates.
 *
 * @param time exact release time, when known.
 * @param details line under the title; left out when blank.
 */
@Composable
fun UpcomingCompactRow(
    coverData: Any?,
    title: String,
    time: LocalTime?,
    details: String,
    dayPosition: DayPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = CompactRowSpacing / 2)
            .clip(compactRowShape(dayPosition.isFirst, dayPosition.isLast))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(CompactRowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CompactRowCover(coverData)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (time != null) {
            Text(
                text = timeText(time),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
