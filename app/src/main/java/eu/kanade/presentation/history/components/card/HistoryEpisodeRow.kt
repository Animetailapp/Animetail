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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgressState
import eu.kanade.domain.history.distinctItemName
import eu.kanade.domain.history.progressState
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.components.HistoryProgressBar
import eu.kanade.presentation.history.components.progressText
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.presentation.history.finishedLabel
import eu.kanade.presentation.history.itemLabel
import eu.kanade.presentation.util.formatEpisodeNumber
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * One opened episode as a tile of the card's segmented list: its number, when it was opened and how far it got.
 * Tapping anywhere resumes it; [isLatest] marks the newest row, which also carries the play button.
 */
@Composable
fun HistoryEpisodeRow(
    entry: HistoryEntry,
    viewedTime: String,
    media: HistoryMedia,
    shape: Shape,
    isLatest: Boolean,
    actions: HistoryActions,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = entry.progressState(media)
    val label = media.itemLabel(entry)
    val name = entry.distinctItemName().takeIf { entry.hasNumber }
    val status = if (state == HistoryProgressState.Finished) media.finishedLabel() else media.progressText(entry)
    val description = listOfNotNull(label, name, viewedTime, status).joinToString(", ")
    val resumeLabel = stringResource(MR.strings.action_resume)
    val removeLabel = stringResource(MR.strings.history_remove_entry)
    val menuLabel = stringResource(MR.strings.action_menu)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .combinedClickable(onClick = { actions.onClickResume(entry) }, onLongClick = onLongClick)
                .clearAndSetSemantics {
                    contentDescription = description
                    onClick(resumeLabel) {
                        actions.onClickResume(entry)
                        true
                    }
                    customActions = listOf(
                        CustomAccessibilityAction(removeLabel) {
                            actions.onRemove(listOf(entry.historyId))
                            true
                        },
                        CustomAccessibilityAction(menuLabel) {
                            onLongClick()
                            true
                        },
                    )
                }
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HistoryNumberBadge(
                number = entry.takeIf { it.hasNumber }?.let { formatEpisodeNumber(it.number) },
                media = media,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name ?: label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = supportingLine(label.takeIf { name != null }, viewedTime, status),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.progressFraction()?.let {
                    HistoryProgressBar(
                        fraction = it,
                        modifier = Modifier.padding(top = 6.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }
            HistoryEpisodeTrailing(state = state, isLatest = isLatest, onResume = { actions.onClickResume(entry) })
        }
    }
}

private fun HistoryProgressState.progressFraction(): Float? = when (this) {
    is HistoryProgressState.TimeLeft -> fraction
    is HistoryProgressState.Page -> fraction
    else -> null
}
