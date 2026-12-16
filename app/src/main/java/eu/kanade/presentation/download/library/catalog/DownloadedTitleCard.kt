package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DownloadArtwork
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.presentation.download.library.components.downloadSizeText
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DownloadedTitleCard(
    title: DownloadedTitle,
    anime: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val selectLabel = stringResource(TLMR.strings.downloads_select)
    Surface(
        shape = MaterialTheme.shapes.large,
        border = if (selected) {
            BorderStroke(
                3.dp,
                MaterialTheme.colorScheme.primary,
            )
        } else {
            null
        },
        modifier = Modifier.padding(horizontal = 8.dp),
    ) {
        DownloadArtwork(
            cover = title.cover,
            anime = anime,
            modifier = Modifier.fillMaxWidth().aspectRatio(0.68f)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = selectLabel)
                .semantics { this.selected = selected },
        ) {
            if (selected) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape).padding(4.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            title.bytes?.let { bytes ->
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(9.dp),
                    color = DownloadLibraryColors.titleSizeBadge,
                    contentColor = DownloadLibraryColors.foreground,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        downloadSizeText(bytes),
                        Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    title.title,
                    color = DownloadLibraryColors.foreground,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    downloadCountText(anime, title.count),
                    color = DownloadLibraryColors.foreground,
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    title.sourceName,
                    color = DownloadLibraryColors.foreground.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!title.inLibrary) {
                    Text(
                        stringResource(TLMR.strings.downloads_outside_library),
                        style = MaterialTheme.typography.labelSmall,
                        color = DownloadLibraryColors.foreground.copy(alpha = 0.82f),
                    )
                }
            }
        }
    }
}
