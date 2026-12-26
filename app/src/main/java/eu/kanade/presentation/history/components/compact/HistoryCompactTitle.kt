package eu.kanade.presentation.history.components.compact

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryRow
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import eu.kanade.presentation.history.components.HistorySwipeToRemove
import eu.kanade.presentation.history.components.historyRowColor
import java.time.format.DateTimeFormatter

/**
 * One title of a day in a single short row that resumes its latest episode. The other episodes opened that day unfold
 * under it, so a week of history fits in a few screens.
 */
@Composable
fun HistoryCompactTitle(
    row: HistoryRow,
    media: HistoryMedia,
    shape: CornerBasedShape,
    timeFormatter: DateTimeFormatter,
    actions: HistoryActions,
    selection: HistorySelectionState,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val older = row.entries.drop(1)
    val square = CornerSize(0.dp)
    val titleShape = if (expanded) shape.copy(bottomStart = square, bottomEnd = square) else shape
    val lastEpisodeShape = shape.copy(topStart = square, topEnd = square)

    Column(modifier = modifier.fillMaxWidth().animateContentSize()) {
        HistorySwipeToRemove(
            onRemove = { actions.onRemove(row.entryIds) },
            enabled = !selection.isActive,
            shape = titleShape,
        ) {
            CompactSurface(selected = selection.isSelected(row.entryIds), shape = titleShape) {
                HistoryCompactRow(
                    row = row,
                    media = media,
                    timeFormatter = timeFormatter,
                    actions = actions,
                    selection = selection,
                    expanded = expanded,
                    onToggleExpanded = { expanded = !expanded },
                    onOpenMenu = onOpenMenu,
                )
            }
        }
        if (expanded) {
            older.forEachIndexed { index, entry ->
                val episodeShape = if (index == older.lastIndex) lastEpisodeShape else RectangleShape
                key(entry.historyId) {
                    HistorySwipeToRemove(
                        onRemove = { actions.onRemove(listOf(entry.historyId)) },
                        enabled = !selection.isActive,
                        shape = episodeShape,
                    ) {
                        CompactSurface(
                            selected = selection.isSelected(listOf(entry.historyId)),
                            shape = episodeShape,
                        ) {
                            HistoryCompactEpisode(
                                entry = entry,
                                media = media,
                                timeFormatter = timeFormatter,
                                actions = actions,
                                selection = selection,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSurface(selected: Boolean, shape: Shape, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(
        colors.historyRowColor(colors.surfaceContainerLow, selected),
        label = "compactRow",
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = color,
        contentColor = colors.onSurface,
        content = content,
    )
}
