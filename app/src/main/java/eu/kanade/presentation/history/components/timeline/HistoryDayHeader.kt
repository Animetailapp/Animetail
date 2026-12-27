package eu.kanade.presentation.history.components.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.historyDayLabel
import eu.kanade.presentation.history.subtitle
import eu.kanade.presentation.history.title
import eu.kanade.tachiyomi.util.lang.toLocalDate
import kotlinx.datetime.LocalDate
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource

// Centered on the first line of the title: 12 dp top padding plus half of titleMedium's 24 sp line.
private val DotCenterY = 24.dp
private val CompactDotCenterY = 18.dp

// Phones in landscape: the sticky header gives up its second line to leave room for the cards.
private const val COMPACT_HEIGHT_DP = 480

/** Sticky day header: relative name, the rest of the date and how many titles were opened that day. */
@Composable
fun HistoryDayHeader(
    date: LocalDate,
    titleCount: Int,
    insets: TimelineInsets,
    isFirstDay: Boolean,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = remember(date) { date.historyDayLabel(System.currentTimeMillis().toLocalDate()) }
    val colors = MaterialTheme.colorScheme
    val isCompact = singleLine || LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .timelineRail(
                insets = insets,
                lineColor = colors.outlineVariant,
                dotColor = colors.primary,
                dotY = if (isCompact) CompactDotCenterY else DotCenterY,
                lineStartsAtDot = isFirstDay,
            )
            .padding(
                start = insets.start,
                end = 16.dp,
                top = if (isCompact) 6.dp else 12.dp,
                bottom = if (isCompact) 6.dp else 10.dp,
            )
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = if (isCompact) Alignment.CenterVertically else Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isCompact) {
            Text(
                text = "${label.title(date)} · ${label.subtitle(date)}",
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.title(date),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = label.subtitle(date),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Text(
            text = pluralStringResource(MR.plurals.history_day_titles, titleCount, titleCount),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
    }
}
