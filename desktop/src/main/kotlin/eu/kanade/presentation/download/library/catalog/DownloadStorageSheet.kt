package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.download.DownloadedTitleSummary
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.download.library.components.DownloadCover
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.DownloadTexts

/**
 * 1:1 desktop port of Android's `DownloadStorageSheet`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadStorageSheet(
    anime: Boolean,
    titles: List<DownloadedTitleSummary>,
    sourceNameResolver: (Long) -> String,
    storagePath: String?,
    occupiedBytes: Long,
    volumeTotalBytes: Long,
    volumeFreeBytes: Long,
    onTitle: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val largest = remember(titles) { titles.sortedByDescending { it.totalSizeBytes }.take(5) }
    val inLibrary = remember(titles) { titles.count { it.entry.favorite } }
    val sourcesCount = remember(titles) { titles.distinctBy { it.entry.sourceId }.size }
    val accent = DownloadLibraryColors.storageAccent(anime)
    val otherUsedBytes = (volumeTotalBytes - volumeFreeBytes - occupiedBytes).coerceAtLeast(0L)
    val occupiedFraction = if (volumeTotalBytes > 0L) {
        (occupiedBytes.toFloat() / volumeTotalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringRes("downloads_storage_details", "Storage details"),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringRes("action_close", "Close"),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = DownloadLibraryColors.storageInk,
                    contentColor = DownloadLibraryColors.foreground,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${stringRes(
                                "downloads_volume_total",
                                "Total",
                            )}: ${DownloadTexts.formatFileSize(volumeTotalBytes)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        LinearProgressIndicator(
                            progress = { occupiedFraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = accent,
                            trackColor = DownloadLibraryColors.storageFree,
                        )
                        DownloadStorageLegendItem(
                            label = stringRes("label_downloaded", "Downloads"),
                            sizeText = DownloadTexts.formatFileSize(occupiedBytes),
                            color = accent,
                        )
                        DownloadStorageLegendItem(
                            label = stringRes("downloads_other_used", "Other"),
                            sizeText = DownloadTexts.formatFileSize(otherUsedBytes),
                            color = DownloadLibraryColors.storageNeutral,
                        )
                        DownloadStorageLegendItem(
                            label = stringRes("downloads_volume_free", "Free"),
                            sizeText = DownloadTexts.formatFileSize(volumeFreeBytes),
                            color = DownloadLibraryColors.storageFree,
                        )
                    }
                }

                if (titles.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LibraryMetric(
                                label = stringRes("downloads_in_library", "In library"),
                                count = inLibrary,
                            )
                            LibraryMetric(
                                label = stringRes("downloads_outside_library", "Outside library"),
                                count = titles.size - inLibrary,
                            )
                            LibraryMetric(
                                label = stringRes("label_sources", "Sources"),
                                count = sourcesCount,
                            )
                        }
                    }
                }

                if (largest.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringRes("downloads_largest_titles", "Largest titles"),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        largest.forEach { title ->
                            LargestDownloadRow(
                                title = title,
                                sourceName = sourceNameResolver(title.entry.sourceId),
                                onClick = { onTitle(title.entry.id) },
                            )
                        }
                    }
                }

                if (!storagePath.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringRes("downloads_location", "Location"),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                SelectionContainer {
                                    Text(storagePath, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryMetric(label: String, count: Int) {
    Column(
        modifier = Modifier.heightIn(min = 44.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LargestDownloadRow(
    title: DownloadedTitleSummary,
    sourceName: String,
    onClick: () -> Unit,
) {
    val cover = title.entry.customCoverPath ?: title.entry.thumbnailUrl
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DownloadCover(
                cover = cover,
                modifier = Modifier.size(width = 30.dp, height = 42.dp).clip(MaterialTheme.shapes.small),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title.entry.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (sourceName.isNotBlank()) {
                    Text(
                        text = sourceName,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = DownloadTexts.formatFileSize(title.totalSizeBytes),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
