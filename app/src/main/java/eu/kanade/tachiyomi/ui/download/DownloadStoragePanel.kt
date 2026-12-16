package eu.kanade.tachiyomi.ui.download

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

private val StorageInk = Color(0xFF111522)
private val StorageNeutral = Color(0xFF727D9D)
private val StorageFree = Color(0xFF343E55)
private val StorageMuted = Color(0xFFC4CDDF)

@Composable
internal fun DownloadStorageCard(
    anime: Boolean,
    titleCount: Int,
    itemCount: Int,
    occupied: Long?,
    measuring: Boolean,
    volume: DownloadVolume?,
    onDetails: () -> Unit,
) {
    val accent = storageAccent(anime)
    val label = stringResource(TLMR.strings.downloads_storage_details)
    Surface(
        onClick = onDetails,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        shape = MaterialTheme.shapes.extraLarge,
        color = StorageInk,
        contentColor = ArtworkForeground,
    ) {
        Column(
            Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(if (anime) Color(0xFF163448) else Color(0xFF352344), StorageInk),
                    ),
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(18.dp), tint = accent)
                Text(
                    stringResource(TLMR.strings.downloads_storage_heading),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                Surface(color = accent.copy(alpha = 0.16f), contentColor = accent, shape = CircleShape) {
                    Row(
                        Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            stringResource(TLMR.strings.downloads_view_storage),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BannerValue(
                    label = storageCategoryLabel(anime),
                    value = if (measuring) {
                        stringResource(TLMR.strings.downloads_measuring_size)
                    } else {
                        downloadSizeText(occupied)
                    },
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                BannerValue(
                    label = stringResource(TLMR.strings.downloads_volume_free),
                    value = downloadSizeText(volume?.availableBytes),
                    color = ArtworkForeground,
                    modifier = Modifier.weight(1f),
                )
            }
            storageUsage(volume, occupied)?.let { StorageBar(it, accent) }
            Text(
                "${downloadTitleCountText(titleCount)} · ${downloadCountText(anime, itemCount)}",
                color = StorageMuted,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun BannerValue(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = StorageMuted, style = MaterialTheme.typography.labelMedium)
        Text(value, color = color, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun DownloadStorageSheet(
    anime: Boolean,
    catalog: DownloadCatalog,
    occupied: Long?,
    onTitle: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val volume = catalog.volume
    val usage = storageUsage(volume, occupied)
    val titles = catalog.titles
    val largest = remember(titles) {
        titles.filter { (it.bytes ?: 0) > 0 }
            .sortedByDescending { it.bytes }
            .distinctBy { it.folderUri ?: it.id }
            .take(3)
    }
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
                StorageBreakdown(anime, volume, usage, occupied, catalog.measuring)
                if (titles.isNotEmpty()) {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            LibraryMetric(
                                stringResource(TLMR.strings.downloads_in_library),
                                inLibrary,
                                Modifier.weight(0.95f),
                            )
                            LibraryMetric(
                                stringResource(TLMR.strings.downloads_outside_library),
                                titles.size - inLibrary,
                                Modifier.weight(1.2f),
                            )
                            LibraryMetric(
                                stringResource(MR.strings.label_sources),
                                sources,
                                Modifier.weight(0.95f),
                            )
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
) {
    val accent = storageAccent(anime)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = StorageInk,
        contentColor = ArtworkForeground,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BannerValue(
                label = stringResource(TLMR.strings.downloads_volume_total),
                value = downloadSizeText(volume?.totalBytes),
                color = ArtworkForeground,
                modifier = Modifier.fillMaxWidth(),
            )
            usage?.let { StorageBar(it, accent) }
            LegendRow(
                storageCategoryLabel(anime),
                if (measuring) stringResource(TLMR.strings.downloads_measuring_size) else downloadSizeText(occupied),
                accent,
            )
            if (usage?.downloads == null) {
                LegendRow(
                    stringResource(TLMR.strings.downloads_volume_used),
                    downloadSizeText(usage?.used),
                    StorageNeutral,
                )
            } else {
                LegendRow(
                    stringResource(TLMR.strings.downloads_other_used),
                    downloadSizeText(usage.otherUsed),
                    StorageNeutral,
                )
            }
            LegendRow(
                stringResource(TLMR.strings.downloads_volume_free),
                downloadSizeText(volume?.availableBytes),
                StorageFree,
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
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = StorageMuted)
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StorageBar(usage: DownloadStorageUsage, accent: Color) {
    Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)) {
        val downloads = usage.downloads ?: 0L
        for ((bytes, color) in listOf(
            downloads to accent,
            usage.otherUsed to StorageNeutral,
            usage.free to StorageFree,
        )) {
            if (bytes > 0) Box(Modifier.weight(bytes.toFloat()).fillMaxHeight().background(color))
        }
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

private fun storageAccent(anime: Boolean): Color = if (anime) Color(0xFF96DFFF) else Color(0xFFDCC1FA)

@Composable
private fun storageCategoryLabel(anime: Boolean): String =
    stringResource(if (anime) TLMR.strings.downloads_storage_anime else TLMR.strings.downloads_storage_manga)

internal fun storageUsage(volume: DownloadVolume?, occupied: Long?): DownloadStorageUsage? {
    val total = volume?.totalBytes?.takeIf { it > 0L } ?: return null
    val free = volume.availableBytes?.takeIf { it in 0L..total } ?: return null
    val used = total - free
    val downloads = occupied?.takeIf { it in 0L..used }
    return DownloadStorageUsage(downloads, used - (downloads ?: 0L), free)
}

internal data class DownloadStorageUsage(val downloads: Long?, val otherUsed: Long, val free: Long) {
    val used get() = otherUsed + (downloads ?: 0L)
}
