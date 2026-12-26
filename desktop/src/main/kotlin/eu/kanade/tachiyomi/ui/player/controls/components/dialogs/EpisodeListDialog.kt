package eu.kanade.tachiyomi.ui.player.controls.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

/**
 * Pure JVM episode entry for [EpisodeListDialog].
 */
data class EpisodeListEntry(
    val id: Long,
    val title: String,
    val dateText: String? = null,
    val scanlator: String? = null,
    val seen: Boolean = false,
    val bookmarked: Boolean = false,
    val fillermarked: Boolean = false,
)

/**
 * 1:1 desktop port of Android's `EpisodeListDialog`.
 */
@Composable
fun EpisodeListDialog(
    currentEpisodeId: Long,
    episodes: List<EpisodeListEntry>,
    onBookmarkClicked: (Long, Boolean) -> Unit,
    onFillermarkClicked: (Long, Boolean) -> Unit,
    onEpisodeClicked: (Long) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val currentIndex = episodes.indexOfFirst { it.id == currentEpisodeId }.coerceAtLeast(0)
    val reversedEpisodes = episodes.reversed()
    val scrollIndex = (reversedEpisodes.lastIndex - currentIndex).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = scrollIndex)

    PlayerDialog(
        title = stringRes("episodes", "Episodes"),
        onDismiss = onDismissRequest,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            state = listState,
        ) {
            items(
                items = reversedEpisodes,
                key = { "episode-${it.id}" },
            ) { episode ->
                EpisodeListItem(
                    episode = episode,
                    isCurrentEpisode = episode.id == currentEpisodeId,
                    onBookmarkClicked = onBookmarkClicked,
                    onFillermarkClicked = onFillermarkClicked,
                    onEpisodeClicked = onEpisodeClicked,
                )
            }
        }
    }
}

@Composable
private fun EpisodeListItem(
    episode: EpisodeListEntry,
    isCurrentEpisode: Boolean,
    onBookmarkClicked: (Long, Boolean) -> Unit,
    onFillermarkClicked: (Long, Boolean) -> Unit,
    onEpisodeClicked: (Long) -> Unit,
) {
    val defaultColor = MaterialTheme.colorScheme.onSurface
    val bookmarkAlpha = if (episode.bookmarked) 1f else 0.38f
    val bookmarkColor = if (episode.bookmarked) MaterialTheme.colorScheme.primary else defaultColor
    val fillermarkAlpha = if (episode.fillermarked) 1f else 0.38f
    val fillermarkColor = if (episode.fillermarked) MaterialTheme.colorScheme.tertiary else defaultColor
    val episodeColor = when {
        episode.bookmarked -> bookmarkColor
        episode.fillermarked -> fillermarkColor
        else -> defaultColor
    }
    val textAlpha = if (episode.seen) 0.5f else 1f
    val textWeight = if (isCurrentEpisode) FontWeight.Bold else FontWeight.Normal
    val textStyle = if (isCurrentEpisode) FontStyle.Italic else FontStyle.Normal

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEpisodeClicked(episode.id) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onBookmarkClicked(episode.id, !episode.bookmarked) }) {
            Icon(
                imageVector = Icons.Filled.Bookmark,
                contentDescription = null,
                tint = bookmarkColor,
                modifier = Modifier.alpha(bookmarkAlpha),
            )
        }
        IconButton(onClick = { onFillermarkClicked(episode.id, !episode.fillermarked) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Label,
                contentDescription = null,
                tint = fillermarkColor,
                modifier = Modifier.alpha(fillermarkAlpha),
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = episode.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = episodeColor,
                fontWeight = textWeight,
                fontStyle = textStyle,
                modifier = Modifier.alpha(textAlpha),
            )
            val meta = listOfNotNull(
                episode.dateText?.takeIf { it.isNotBlank() },
                episode.scanlator?.takeIf { it.isNotBlank() },
            ).joinToString(" • ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = episodeColor,
                    fontWeight = textWeight,
                    fontStyle = textStyle,
                    modifier = Modifier.alpha(textAlpha),
                )
            }
        }
    }
}
