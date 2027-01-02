package eu.kanade.presentation.history.components.card

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgressState
import eu.kanade.domain.history.progressFraction
import eu.kanade.domain.history.progressState
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import eu.kanade.presentation.history.components.HistoryProgressBar
import eu.kanade.presentation.history.components.HistoryThumbnail
import eu.kanade.presentation.history.components.historyRowColor
import eu.kanade.presentation.history.components.progressText
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.presentation.history.finishedLabel
import eu.kanade.presentation.history.itemTitle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * One opened episode as a tile of the card's segmented list: its image when it has one, its number and name, when it was
 * opened and how far it got. Tapping anywhere resumes it; [isLatest] marks the newest row, which also carries the play button.
 */
@Composable
fun HistoryEpisodeRow(
    entry: HistoryEntry,
    viewedTime: String,
    media: HistoryMedia,
    shape: Shape,
    isLatest: Boolean,
    actions: HistoryActions,
    selection: HistorySelectionState,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = entry.progressState(media)
    val title = media.itemTitle(entry)
    val status = if (state == HistoryProgressState.Finished) media.finishedLabel() else media.progressText(entry)
    val description = listOfNotNull(title, viewedTime, status).joinToString(", ")
    val resumeLabel = stringResource(MR.strings.action_resume)
    val removeLabel = stringResource(MR.strings.history_remove_entry)
    val menuLabel = stringResource(MR.strings.action_menu)
    val selectLabel = stringResource(TLMR.strings.history_select)
    val selected = selection.isSelected(listOf(entry.historyId))
    val onSelect = { selection.toggle(listOf(entry.historyId)) }
    val onClick = { if (selection.isActive) onSelect() else actions.onClickResume(entry) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.historyRowColor(MaterialTheme.colorScheme.surfaceContainerHigh, selected),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .combinedClickable(onClick = onClick, onLongClick = onSelect)
                .clearAndSetSemantics {
                    contentDescription = description
                    if (selection.isActive) this.selected = selected
                    onClick(if (selection.isActive) selectLabel else resumeLabel) {
                        onClick()
                        true
                    }
                    customActions = listOf(
                        CustomAccessibilityAction(removeLabel) {
                            actions.onRemove(listOf(entry.historyId))
                            true
                        },
                        CustomAccessibilityAction(selectLabel) {
                            onSelect()
                            true
                        },
                        CustomAccessibilityAction(menuLabel) {
                            onOpenMenu()
                            true
                        },
                    )
                }
                .heightIn(min = 48.dp)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HistoryThumbnail(entry.previewUrl)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = supportingLine(viewedTime, status),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.progressFraction()?.let {
                    HistoryProgressBar(
                        fraction = it,
                        modifier = Modifier.padding(top = 4.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }
            HistoryEpisodeTrailing(state = state, isLatest = isLatest, onResume = onClick)
        }
    }
}
