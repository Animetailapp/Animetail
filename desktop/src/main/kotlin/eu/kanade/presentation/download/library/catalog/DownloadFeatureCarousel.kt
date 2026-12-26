package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.animetail.desktop.download.DownloadedTitleSummary
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.download.library.components.DownloadLibraryColors
import eu.kanade.presentation.download.library.components.DownloadTexts
import kotlinx.coroutines.launch

/**
 * 1:1 desktop port of Android's `DownloadFeatureCarousel`.
 */
@Composable
fun DownloadFeatureCarousel(
    titles: List<DownloadedTitleSummary>,
    sourceNameResolver: (Long) -> String,
    anime: Boolean,
    selected: Set<Long>,
    onTitle: (Long) -> Unit,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (titles.isEmpty()) return
    val pager = rememberPagerState { titles.size }
    val scope = rememberCoroutineScope()
    val ink = DownloadLibraryColors.ink(anime)
    val accent = DownloadLibraryColors.accent(anime)

    BoxWithConstraints(modifier.fillMaxWidth().background(ink)) {
        val artworkHeight = minOf(maxWidth, 360.dp)
        val inlineCount = maxWidth >= 320.dp * LocalDensity.current.fontScale
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth(),
            key = { titles[it].entry.id },
        ) { index ->
            val title = titles[index]
            DownloadFeatureCard(
                title = title,
                sourceName = sourceNameResolver(title.entry.sourceId),
                anime = anime,
                artworkHeight = artworkHeight,
                inlineCount = inlineCount,
                hasIndicators = titles.size > 1,
                selected = title.entry.id in selected,
                onClick = { onTitle(title.entry.id) },
                onLongClick = { onSelect(title.entry.id) },
            )
        }
        if (titles.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.Center,
            ) {
                titles.indices.forEach { index ->
                    val active = index == pager.currentPage
                    val label = stringRes("downloads_carousel_position", "%1\$d of %2\$d", index + 1, titles.size)
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .selectable(selected = active, role = Role.Tab) {
                                scope.launch { pager.animateScrollToPage(index) }
                            }
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 18.dp else 5.dp, height = 5.dp)
                                .background(
                                    if (active) accent else DownloadLibraryColors.foreground.copy(alpha = 0.56f),
                                    CircleShape,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadFeatureCard(
    title: DownloadedTitleSummary,
    sourceName: String,
    anime: Boolean,
    artworkHeight: Dp,
    inlineCount: Boolean,
    hasIndicators: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val ink = DownloadLibraryColors.ink(anime)
    val accent = DownloadLibraryColors.accent(anime)
    val selectLabel = stringRes("downloads_select", "Select")
    val cover = title.entry.customCoverPath ?: title.entry.thumbnailUrl

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(artworkHeight)
            .clipToBounds()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = selectLabel,
                role = Role.Button,
            )
            .semantics { this.selected = selected },
    ) {
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.42f to Color.Transparent,
                        0.75f to ink.copy(alpha = 0.80f),
                        1f to ink,
                    ),
                )
                .padding(top = 48.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = if (hasIndicators) 40.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = accent)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = title.entry.title,
                            color = DownloadLibraryColors.foreground,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOfNotNull(
                            sourceName.takeIf { it.isNotBlank() },
                            title.totalSizeBytes.takeIf { it > 0L }?.let { DownloadTexts.formatFileSize(it) },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = DownloadLibraryColors.foreground.copy(alpha = 0.84f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (inlineCount) {
                        DownloadFeatureCount(title.downloadedCount, accent, ink)
                    }
                }
                if (!inlineCount) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        DownloadFeatureCount(title.downloadedCount, accent, ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadFeatureCount(count: Int, accent: Color, ink: Color) {
    Surface(
        color = accent,
        contentColor = ink,
        shape = CircleShape,
    ) {
        Text(
            text = count.toString(),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
