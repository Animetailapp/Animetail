package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.download.library.components.DownloadCover
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadStorageUsage
import eu.kanade.tachiyomi.ui.download.library.domain.largestDownloads
import eu.kanade.tachiyomi.ui.download.library.domain.storageUsage
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadStorageSheet(
    anime: Boolean,
    catalog: DownloadCatalog,
    occupied: Long?,
    onTitle: (Long) -> Unit,
    onRecalculate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val volume = catalog.volume
    val usage = storageUsage(volume, occupied)
    val titles = catalog.titles
    val largest = remember(titles) { largestDownloads(titles) }
    val inLibrary = remember(titles) { titles.count { it.inLibrary } }
    val sources = remember(titles) { titles.distinctBy { it.sourceId }.size }

    AdaptiveSheet(onDismissRequest = onDismiss, swipeDismissThreshold = 120.dp) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(TLMR.strings.downloads_storage_details),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, stringResource(MR.strings.action_close))
                }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StorageBreakdown(anime, volume, usage, occupied, catalog.measuring, catalog.progress)
                TextButton(
                    onClick = onRecalculate,
                    enabled = !catalog.measuring,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(stringResource(TLMR.strings.downloads_recalculate_size))
                }
                if (titles.isNotEmpty()) {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        // Sized by their labels rather than equal shares, so a long label only wraps when the row
                        // is really too narrow for all three.
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LibraryMetric(
                                stringResource(TLMR.strings.downloads_in_library),
                                inLibrary,
                                Modifier.padding(end = 14.dp),
                            )
                            LibraryMetric(
                                stringResource(TLMR.strings.downloads_outside_library),
                                titles.size - inLibrary,
                                Modifier.padding(end = 14.dp),
                            )
                            LibraryMetric(stringResource(MR.strings.label_sources), sources)
                        }
                    }
                }
                if (largest.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(TLMR.strings.downloads_largest_titles),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        largest.forEach { title ->
                            LargestDownload(title) { onTitle(title.id) }
                        }
                    }
                }
                if (volume != null) {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    stringResource(TLMR.strings.downloads_location),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                SelectionContainer {
                                    Text(volume.path, style = MaterialTheme.typography.bodySmall)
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
private fun StorageBreakdown(
    anime: Boolean,
    volume: DownloadVolume?,
    usage: DownloadStorageUsage?,
    occupied: Long?,
    measuring: Boolean,
    progress: String,
) {
    val accent = DownloadLibraryColors.storageAccent(anime)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = DownloadLibraryColors.storageInk,
        contentColor = DownloadLibraryColors.foreground,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BannerValue(
                label = stringResource(TLMR.strings.downloads_volume_total),
                value = downloadSizeText(volume?.totalBytes),
                color = DownloadLibraryColors.foreground,
                modifier = Modifier.fillMaxWidth(),
            )
            usage?.let { StorageBar(it, accent) }
            LegendRow(
                storageCategoryLabel(anime),
                if (measuring) {
                    "${stringResource(TLMR.strings.downloads_measuring_size)} $progress"
                } else {
                    downloadSizeText(occupied)
                },
                accent,
            )
            if (usage?.downloads == null) {
                LegendRow(
                    stringResource(TLMR.strings.downloads_volume_used),
                    downloadSizeText(usage?.used),
                    DownloadLibraryColors.storageNeutral,
                )
            } else {
                LegendRow(
                    stringResource(TLMR.strings.downloads_other_used),
                    downloadSizeText(usage.otherUsed),
                    DownloadLibraryColors.storageNeutral,
                )
            }
            LegendRow(
                stringResource(TLMR.strings.downloads_volume_free),
                downloadSizeText(volume?.availableBytes),
                DownloadLibraryColors.storageFree,
            )
        }
    }
}

@Composable
private fun LegendRow(label: String, value: String, color: Color) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = DownloadLibraryColors.storageMuted,
        )
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun LibraryMetric(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(modifier.heightIn(min = 46.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LargestDownload(title: DownloadedTitle, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DownloadCover(title.cover, Modifier.size(width = 30.dp, height = 42.dp).clip(MaterialTheme.shapes.small))
            Column(Modifier.weight(1f)) {
                Text(
                    title.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    title.sourceName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                downloadSizeText(title.bytes),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
