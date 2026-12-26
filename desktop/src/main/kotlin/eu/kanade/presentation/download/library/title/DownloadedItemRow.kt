package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.DownloadTexts
import eu.kanade.presentation.download.library.components.downloadDetailContent

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DownloadedItemRow(
    item: DownloadedItem,
    anime: Boolean,
    gallery: Boolean,
    compact: Boolean,
    overlay: Boolean,
    opening: Boolean,
    cover: Any?,
    resuming: Boolean,
    reader: DownloadItemMetadataReader,
    selected: Boolean,
    selecting: Boolean,
    actions: DownloadItemActions,
    onShowDetails: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val onSelect = { actions.onToggleSelection(item.id) }
    val onOpen = { actions.onOpen(item, null) }
    val duration by rememberDownloadDuration(item, anime, reader)
    val cachedThumbnail = remember(item.file) { item.file?.let(reader.getCachedThumbnail) }
    val extractedThumbnail by rememberDownloadedThumbnail(item.file, cachedThumbnail, reader)
    val artworkPreview = extractedThumbnail ?: item.previewUrl?.takeIf(String::isNotBlank)
    val colors = MaterialTheme.colorScheme
    val fileInfo = listOfNotNull(
        item.file?.let { DownloadTexts.formatFileSize(it.bytes) },
        item.scanlator?.takeIf(String::isNotBlank),
    ).joinToString(" · ")

    val statusAndFile: @Composable () -> Unit = {
        val started = item.started && !item.finished
        val status = when {
            item.finished -> stringRes("completed", "Finished")
            started -> stringRes("downloads_filter_in_progress", "In progress")
            else -> stringRes("label_downloaded", "Downloaded")
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.finished) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (started) colors.primary else colors.onSurface,
                )
                if (item.bookmarked) {
                    Icon(
                        imageVector = Icons.Outlined.Bookmark,
                        contentDescription = stringRes("action_filter_bookmarked", "Bookmarked"),
                        modifier = Modifier.size(14.dp),
                        tint = colors.primary,
                    )
                }
            }
            if (fileInfo.isNotBlank()) {
                Text(fileInfo, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }

    val menuSlot: @Composable () -> Unit = {
        if (selecting) {
            IconButton(onClick = onSelect, enabled = !opening) {
                Icon(
                    imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = stringRes("downloads_select", "Select"),
                )
            }
        } else {
            DownloadedItemMenu(
                anime = anime,
                item = item,
                onDetails = onShowDetails,
                compactArtwork = gallery && overlay,
                enabled = !opening,
                onOpen = onOpen,
                onAlternatePlayer = { external -> actions.onOpen(item, external) },
                onCast = actions.onCast?.let { cast -> { cast(item) } },
                onToggleFinished = { actions.onToggleFinished(item) },
                onToggleBookmark = { actions.onToggleBookmark(item) },
                onDelete = onRequestDelete,
            )
        }
    }

    val openItem = Modifier.combinedClickable(
        enabled = !opening,
        onClick = if (selecting) onSelect else onOpen,
        onLongClick = onSelect,
        onLongClickLabel = stringRes("downloads_select", "Select"),
    )
    val rowColor = when {
        selected -> colors.secondaryContainer
        resuming -> colors.surfaceContainerHigh
        else -> colors.surfaceContainerLow
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            color = rowColor,
            shape = MaterialTheme.shapes.large,
            border = if (selected || resuming) {
                BorderStroke(1.dp, colors.primary.copy(alpha = if (selected) 1f else 0.45f))
            } else {
                null
            },
            modifier = Modifier
                .downloadDetailContent(if (compact) 8.dp else 16.dp)
                .padding(bottom = if (gallery) 14.dp else 8.dp)
                .semantics { this.selected = selected },
        ) {
            if (gallery) {
                Column(openItem) {
                    val durationText = duration?.let { formatElapsedDurationMs(it) }
                    DownloadedEpisodeArtwork(
                        cover = cover,
                        preview = artworkPreview,
                        title = item.name.takeIf { overlay },
                        duration = durationText.takeIf { overlay },
                        showPlay = anime && !selecting && overlay,
                        compact = compact,
                        anime = anime,
                        actions = menuSlot.takeIf { overlay },
                    )
                    Box(Modifier.fillMaxWidth().background(DownloadLibraryColors.panel(anime))) {
                        Column(Modifier.fillMaxWidth()) {
                            val accent = DownloadLibraryColors.accent(anime)
                            item.progressFraction(duration)?.let { progress ->
                                DownloadedItemProgressBar(
                                    progress = progress,
                                    color = accent,
                                    trackColor = accent.copy(alpha = 0.16f),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 14.dp,
                                        top = 11.dp,
                                        bottom = 11.dp,
                                        end = if (overlay) 14.dp else 4.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!overlay) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (durationText != null) {
                                            Text(
                                                text = durationText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    statusAndFile()
                                }
                                if (!overlay) menuSlot()
                            }
                        }
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f).then(openItem).padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (anime) {
                            DownloadedEpisodeThumbnail(
                                item = item,
                                cover = cover,
                                duration = duration,
                                showPlay = !selecting,
                                preview = artworkPreview,
                            )
                        } else {
                            Box(Modifier.width(52.dp).aspectRatio(0.70f).clip(MaterialTheme.shapes.small)) {
                                DownloadedThumbnailImage(
                                    fallback = cover,
                                    thumbnail = artworkPreview,
                                    modifier = Modifier.matchParentSize(),
                                    contentScale = ContentScale.Crop,
                                )
                                item.progressFraction(duration)?.let { progress ->
                                    DownloadedItemProgressBar(
                                        progress = progress,
                                        color = DownloadLibraryColors.accent(anime = false),
                                        trackColor = DownloadLibraryColors.progressTrack,
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            statusAndFile()
                        }
                    }
                    menuSlot()
                }
            }
        }
    }
}

@Composable
private fun DownloadedItemProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier.fillMaxWidth().height(3.dp),
        color = color,
        trackColor = trackColor,
    )
}
