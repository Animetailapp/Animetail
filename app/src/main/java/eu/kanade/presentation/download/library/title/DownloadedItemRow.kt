package eu.kanade.presentation.download.library.title

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.downloadDetailContent
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.tachiyomi.ui.download.library.domain.videoProgress
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.util.system.localizedItemName
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedItemRow(
    item: DownloadedItem,
    anime: Boolean,
    gallery: Boolean,
    compact: Boolean,
    overlay: Boolean,
    opening: Boolean,
    cover: Any,
    resuming: Boolean,
    reader: DownloadItemMetadataReader,
    selected: Boolean,
    selecting: Boolean,
    actions: DownloadItemActions,
    onShowDetails: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val texts = remember(anime) { downloadedItemTexts(anime) }
    val onSelect = { actions.onToggleSelection(item.id) }
    val onOpen = { actions.onOpen(item, null) }
    val duration by rememberDownloadDuration(item, anime, reader)
    val cachedThumbnail = remember(item.file) { item.file?.let(reader.getCachedThumbnail) }
    val extractedThumbnail by rememberDownloadedThumbnail(item.file, cachedThumbnail, reader)
    val artworkPreview = extractedThumbnail ?: item.previewUrl?.takeIf(String::isNotBlank)
    val colors = MaterialTheme.colorScheme
    val itemName = LocalContext.current.localizedItemName(item.name, anime)
    val fileInfo = listOfNotNull(
        item.file?.let { downloadSizeText(it.bytes) },
        item.scanlator?.takeIf(String::isNotBlank),
    ).joinToString(" · ")
    val statusAndFile: @Composable () -> Unit = {
        val started = item.started && !item.finished
        val status = if (started) {
            stringResource(texts.resumeLabel, texts.resumePosition(item.position))
        } else {
            stringResource(texts.statusOf(item))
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
                    status,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (started) colors.primary else colors.onSurface,
                )
                if (item.bookmarked) {
                    Icon(
                        Icons.Outlined.Bookmark,
                        stringResource(MR.strings.action_filter_bookmarked),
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
    val actions: @Composable () -> Unit = {
        if (selecting) {
            IconButton(onClick = onSelect, enabled = !opening) {
                Icon(
                    if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    stringResource(TLMR.strings.downloads_select),
                )
            }
        } else {
            DownloadedItemMenu(
                texts = texts,
                anime = anime,
                onDetails = onShowDetails,
                item = item,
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
        onLongClickLabel = stringResource(TLMR.strings.downloads_select),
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
            modifier = Modifier.downloadDetailContent(if (compact) 8.dp else 16.dp)
                .padding(bottom = if (gallery) 14.dp else 8.dp)
                .semantics { this.selected = selected },
        ) {
            if (gallery) {
                Column(openItem) {
                    val durationText = duration?.let { DateUtils.formatElapsedTime(it / 1000) }
                    DownloadedEpisodeArtwork(
                        cover = cover,
                        preview = artworkPreview,
                        title = itemName.takeIf { overlay },
                        duration = durationText.takeIf { overlay },
                        showPlay = anime && !selecting && overlay,
                        compact = compact,
                        anime = anime,
                        actions = actions.takeIf { overlay },
                    )
                    Box(Modifier.fillMaxWidth().clip(RectangleShape)) {
                        AsyncImage(
                            model = artworkPreview ?: cover,
                            contentDescription = null,
                            modifier = Modifier.matchParentSize().blur(16.dp),
                            contentScale = ContentScale.Crop,
                        )
                        Box(Modifier.matchParentSize().background(DownloadLibraryColors.galleryCardScrim))
                        Column(Modifier.fillMaxWidth()) {
                            item.videoProgress(duration)?.let { progress ->
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
                                    drawStopIndicator = {},
                                    gapSize = 0.dp,
                                    color = DownloadLibraryColors.animeAccent,
                                    trackColor = DownloadLibraryColors.progressTrack,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(
                                        start = 14.dp,
                                        top = 8.dp,
                                        bottom = 8.dp,
                                        end = if (overlay) 14.dp else 4.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!overlay) {
                                        Text(
                                            itemName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (durationText != null) {
                                            Text(
                                                durationText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    statusAndFile()
                                }
                                if (!overlay) actions()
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
                                item,
                                cover,
                                duration,
                                showPlay = !selecting,
                                preview = artworkPreview,
                            )
                        } else {
                            val thumbnailModifier = Modifier.width(52.dp).aspectRatio(0.70f)
                                .clip(MaterialTheme.shapes.small)
                            DownloadedThumbnailImage(
                                fallback = cover,
                                thumbnail = artworkPreview,
                                modifier = thumbnailModifier,
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                itemName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            statusAndFile()
                        }
                    }
                    actions()
                }
            }
        }
    }
}
