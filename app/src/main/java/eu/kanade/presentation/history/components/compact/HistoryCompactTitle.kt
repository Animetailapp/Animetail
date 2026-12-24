package eu.kanade.presentation.history.components.compact

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
    shape: Shape,
    timeFormatter: DateTimeFormatter,
    actions: HistoryActions,
    selection: HistorySelectionState,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val older = row.entries.drop(1)

    Column(modifier = modifier.fillMaxWidth().animateContentSize()) {
        HistorySwipeToRemove(
            onRemove = { actions.onRemove(row.entryIds) },
            enabled = !selection.isActive,
            shape = shape,
        ) {
            CompactSurface(selected = selection.isSelected(row.entryIds), shape = shape) {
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
            older.forEach { entry ->
                key(entry.historyId) {
                    HistorySwipeToRemove(
                        onRemove = { actions.onRemove(listOf(entry.historyId)) },
                        modifier = Modifier.padding(top = 2.dp),
                        enabled = !selection.isActive,
                        shape = RectangleShape,
                    ) {
                        CompactSurface(
                            selected = selection.isSelected(listOf(entry.historyId)),
                            shape = RectangleShape,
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
