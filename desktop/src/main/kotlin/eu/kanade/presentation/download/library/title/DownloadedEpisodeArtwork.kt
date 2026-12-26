package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.download.library.components.DownloadLibraryColors

@Composable
fun DownloadedEpisodeArtwork(
    cover: Any?,
    preview: Any?,
    title: String?,
    duration: String?,
    showPlay: Boolean,
    compact: Boolean,
    anime: Boolean,
    actions: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val minimum = if (compact) 130.dp else 160.dp
        val minHeight = (94.dp * LocalDensity.current.fontScale).coerceAtLeast(minimum)
        val height = (maxWidth / 1.82f).coerceIn(minHeight, maxOf(minHeight, 240.dp))
        Box(Modifier.fillMaxWidth().height(height).background(DownloadLibraryColors.imagePlaceholder)) {
            val backdropModel = preview ?: cover
            if (backdropModel != null) {
                AsyncImage(
                    model = backdropModel,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize().blur(20.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            Box(Modifier.matchParentSize().background(DownloadLibraryColors.artworkScrim))
            DownloadedThumbnailImage(
                fallback = cover,
                thumbnail = preview,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
            val ink = DownloadLibraryColors.ink(anime)
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0.42f to Color.Transparent,
                        0.75f to ink.copy(alpha = 0.80f),
                        1f to ink,
                    ),
                ),
            )
            if (title != null) {
                if (duration != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        shape = MaterialTheme.shapes.small,
                        color = DownloadLibraryColors.artworkDurationBadge,
                        contentColor = DownloadLibraryColors.foreground,
                    ) {
                        Text(
                            text = duration,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                if (actions != null) {
                    Box(Modifier.align(Alignment.TopEnd), contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = DownloadLibraryColors.artworkMenuBackground,
                        ) {}
                        actions()
                    }
                }
                if (showPlay) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = CircleShape,
                        color = DownloadLibraryColors.artworkPlayBackground,
                        contentColor = DownloadLibraryColors.foreground,
                        border = BorderStroke(1.dp, DownloadLibraryColors.foreground.copy(alpha = 0.38f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                }
                Text(
                    text = title,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 9.dp),
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = DownloadLibraryColors.foreground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
