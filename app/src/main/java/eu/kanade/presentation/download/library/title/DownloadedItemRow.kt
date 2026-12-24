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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.downloadDetailContent
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.presentation.download.library.components.downloadedItemTexts
import eu.kanade.tachiyomi.ui.download.library.domain.chapterProgress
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
    val chapterProgress = if (!anime && item.started && !item.finished) {
        val pageCount by rememberDownloadedChapterPageCount(item.file, anime, reader)
        item.chapterProgress(pageCount)
    } else {
        null
    }
    val cachedThumbnail = remember(item.file) { item.file?.let(reader.getCachedThumbnail) }
    val extractedThumbnail by rememberDownloadedThumbnail(item.file, cachedThumbnail, reader)
    val artworkPreview = extractedThumbnail ?: item.previewUrl?.takeIf(String::isNotBlank)
    val colors = MaterialTheme.colorScheme
    val itemName = LocalContext.current.localizedItemName(item.name, anime)
    val fileInfo = listOfNotNull(
        item.file?.let { downloadSizeText(it.bytes) },
        item.scanlator?.takeIf(String::isNotBlank),
        item.file?.keptOriginalBytes?.let {
            stringResource(TLMR.strings.downloads_kept_original, downloadSizeText(it))
        },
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
                onKeepVideo = { keep -> actions.onKeepVideo(setOf(item.id), keep) },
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
                    Box(Modifier.fillMaxWidth().background(DownloadLibraryColors.panel(anime))) {
                        Column(Modifier.fillMaxWidth()) {
                            val accent = DownloadLibraryColors.accent(anime)
                            val progress = if (anime) item.videoProgress(duration) else chapterProgress
                            progress?.let {
                                DownloadedItemProgressBar(
                                    progress = it,
                                    color = accent,
                                    trackColor = accent.copy(alpha = 0.16f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(
                                        start = 14.dp,
                                        top = 11.5.dp,
                                        bottom = 11.5.dp,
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
                            Box(Modifier.width(52.dp).aspectRatio(0.70f).clip(MaterialTheme.shapes.small)) {
                                DownloadedThumbnailImage(
                                    fallback = cover,
                                    thumbnail = artworkPreview,
                                    modifier = Modifier.matchParentSize(),
                                    contentScale = ContentScale.Crop,
                                )
                                chapterProgress?.let {
                                    DownloadedItemProgressBar(
                                        progress = it,
                                        color = DownloadLibraryColors.accent(anime = false),
                                        trackColor = DownloadLibraryColors.progressTrack,
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }
                            }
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
        drawStopIndicator = {},
        gapSize = 0.dp,
        color = color,
        trackColor = trackColor,
    )
}
