package eu.kanade.presentation.download.library.catalog

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import eu.kanade.presentation.components.MediaSegment
import eu.kanade.presentation.components.MediaSegmentTabs
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import tachiyomi.i18n.MR

private val MediaSegments = listOf(
    MediaSegment(Icons.Outlined.VideoLibrary, MR.strings.label_anime),
    MediaSegment(Icons.Outlined.Book, MR.strings.label_manga),
)

@Composable
internal fun DownloadMediaTabs(
    anime: Boolean,
    enabled: Boolean,
    followsCarousel: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (followsCarousel) DownloadLibraryColors.accent(anime) else colors.primary
    val background = if (followsCarousel) DownloadLibraryColors.panel(anime) else colors.surfaceContainer
    val inactiveContent = if (followsCarousel) {
        DownloadLibraryColors.foreground.copy(alpha = 0.78f)
    } else {
        colors.onSurfaceVariant
    }
    MediaSegmentTabs(
        segments = MediaSegments,
        selectedIndex = if (anime) 0 else 1,
        onSelect = { onSelect(it == 0) },
        background = { background },
        accent = accent,
        inactiveContent = inactiveContent,
        enabled = enabled,
    )
}
