package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.presentation.download.library.components.downloadTitleCountText
import eu.kanade.tachiyomi.ui.download.library.domain.storageUsage
import eu.kanade.tachiyomi.ui.download.library.model.DownloadVolume
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadStorageCard(
    anime: Boolean,
    titleCount: Int,
    itemCount: Int,
    occupied: Long?,
    measuring: Boolean,
    progress: String,
    volume: DownloadVolume?,
    onDetails: () -> Unit,
) {
    val accent = DownloadLibraryColors.storageAccent(anime)
    val label = stringResource(TLMR.strings.downloads_storage_details)
    Surface(
        onClick = onDetails,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        shape = MaterialTheme.shapes.extraLarge,
        color = DownloadLibraryColors.storageInk,
        contentColor = DownloadLibraryColors.foreground,
    ) {
        Column(
            Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(DownloadLibraryColors.storageGradientStart(anime), DownloadLibraryColors.storageInk),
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
                        "${stringResource(TLMR.strings.downloads_measuring_size)} $progress"
                    } else {
                        downloadSizeText(occupied)
                    },
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                BannerValue(
                    label = stringResource(TLMR.strings.downloads_volume_free),
                    value = downloadSizeText(volume?.availableBytes),
                    color = DownloadLibraryColors.foreground,
                    modifier = Modifier.weight(1f),
                )
            }
            storageUsage(volume, occupied)?.let { StorageBar(it, accent) }
            Text(
                "${downloadTitleCountText(titleCount)} · ${downloadCountText(anime, itemCount)}",
                color = DownloadLibraryColors.storageMuted,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
