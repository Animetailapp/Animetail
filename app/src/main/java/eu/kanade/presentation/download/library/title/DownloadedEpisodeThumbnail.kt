package eu.kanade.presentation.download.library.title

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.tachiyomi.ui.download.library.domain.videoProgress
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem

@Composable
internal fun DownloadedThumbnailImage(
    fallback: Any,
    thumbnail: Any?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
    var thumbnailFailed by remember(thumbnail) { mutableStateOf(false) }
    Box(
        modifier
            .clip(RectangleShape)
            .background(
                if (thumbnail == null ||
                    thumbnailFailed
                ) {
                    Color.Transparent
                } else {
                    DownloadLibraryColors.imagePlaceholder
                },
            ),
    ) {
        if (thumbnail == null || thumbnailFailed) {
            AsyncImage(
                model = fallback,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
            )
        }
        if (thumbnail != null && !thumbnailFailed) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                onError = { thumbnailFailed = true },
            )
        }
    }
}

@Composable
internal fun DownloadedEpisodeThumbnail(
    item: DownloadedItem,
    cover: Any,
    duration: Long?,
    showPlay: Boolean,
    preview: Any?,
) {
    val colors = MaterialTheme.colorScheme
    val width = if (LocalDensity.current.fontScale > 1.25f) 96.dp else 124.dp
    Box(Modifier.width(width).aspectRatio(16f / 9f).clip(MaterialTheme.shapes.small)) {
        DownloadedThumbnailImage(
            fallback = cover,
            thumbnail = preview,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        if (showPlay) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                shape = CircleShape,
                color = DownloadLibraryColors.playBadge,
                contentColor = DownloadLibraryColors.foreground,
            ) {
                Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.padding(4.dp).size(14.dp))
            }
        }
        duration?.let {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = DownloadLibraryColors.durationBadge,
                contentColor = DownloadLibraryColors.foreground,
            ) {
                Text(
                    DateUtils.formatElapsedTime(it / 1000),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        item.videoProgress(duration)?.let { progress ->
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                drawStopIndicator = {},
                gapSize = 0.dp,
                color = colors.primary,
                trackColor = DownloadLibraryColors.progressTrack,
            )
        }
    }
}
