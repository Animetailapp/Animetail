package eu.kanade.presentation.history.components.card

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.bannerArt
import eu.kanade.presentation.history.components.ArtworkPill
import eu.kanade.presentation.history.components.HistoryPoster
import eu.kanade.presentation.history.components.HistorySelectedMark
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

private val BannerHeight = 112.dp
private val PosterTop = 64.dp
private val PosterShape = RoundedCornerShape(14.dp)

/** Banner with the cover overlapping its bottom edge, the title beside it and a one-line summary under it. */
@Composable
fun HistoryTitleHeader(
    entry: HistoryEntry,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
    onSelect: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics { this.selected = selected }
            .combinedClickable(
                onClickLabel = stringResource(MR.strings.history_open_details),
                onLongClickLabel = stringResource(TLMR.strings.history_select),
                onClick = onClick,
                onLongClick = onSelect,
            ),
    ) {
        HistoryTitleBanner(art = entry.bannerArt, modifier = Modifier.fillMaxWidth().height(BannerHeight))
        if (entry.sourceName.isNotEmpty()) {
            ArtworkPill(
                text = entry.sourceName,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).widthIn(max = 180.dp),
            )
        }
        // The text is anchored to the poster's bottom, so the library chip pushes the title up into the
        // banner instead of pushing the episodes down.
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = PosterTop, bottom = 14.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(
                modifier = Modifier
                    .clip(PosterShape)
                    .combinedClickable(
                        onClickLabel = stringResource(MR.strings.history_open_details),
                        onLongClickLabel = stringResource(MR.strings.action_menu),
                        onClick = onClick,
                        onLongClick = onOpenMenu,
                    ),
            ) {
                HistoryPoster(
                    cover = entry.coverData,
                    modifier = Modifier.size(width = 72.dp, height = 104.dp),
                    shape = PosterShape,
                )
                if (selected) HistorySelectedMark()
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp),
            ) {
                Text(
                    text = entry.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (entry.isInLibrary) {
                    LibraryChip(modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun LibraryChip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = stringResource(MR.strings.in_library),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
