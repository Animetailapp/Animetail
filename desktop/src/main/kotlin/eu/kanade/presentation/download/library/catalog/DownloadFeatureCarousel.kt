package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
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
                    .padding(bottom = 6.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.Center,
            ) {
                titles.indices.forEach { index ->
                    val active = index == pager.currentPage
                    val label = stringRes("downloads_carousel_position", "%1\$d of %2\$d", index + 1, titles.size)
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 24.dp)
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
                                    if (active) accent else DownloadLibraryColors.foreground.copy(alpha = 0.52f),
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
    hasIndicators: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val ink = DownloadLibraryColors.ink(anime)
    val accent = DownloadLibraryColors.accent(anime)
    val selectLabel = stringRes("downloads_select", "Select")
    val cover = title.entry.customCoverPath ?: title.entry.thumbnailUrl
    val bg = title.entry.backgroundUrl ?: cover

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.08f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = ink),
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = selectLabel,
                role = Role.Button,
            )
            .semantics { this.selected = selected },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bg != null) {
                AsyncImage(
                    model = bg,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to ink.copy(alpha = 0.96f),
                            0.55f to ink.copy(alpha = 0.80f),
                            1.0f to ink.copy(alpha = 0.36f),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.65f to ink.copy(alpha = 0.35f),
                            1.0f to ink.copy(alpha = 0.85f),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 18.dp,
                        bottom = if (hasIndicators) 28.dp else 18.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (cover != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxHeight().aspectRatio(2f / 3f),
                    ) {
                        AsyncImage(
                            model = cover,
                            contentDescription = title.entry.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selected) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = accent)
                        }
                        Surface(
                            color = accent.copy(alpha = 0.2f),
                            contentColor = accent,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "${title.downloadedCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        val meta = listOfNotNull(
                            sourceName.takeIf { it.isNotBlank() },
                            title.totalSizeBytes.takeIf { it > 0L }?.let { DownloadTexts.formatFileSize(it) },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = DownloadLibraryColors.foreground.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = title.entry.title,
                        color = DownloadLibraryColors.foreground,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ink),
                    ) {
                        Icon(
                            imageVector = if (anime) Icons.Default.PlayArrow else Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringRes("action_open_in_browser", "Open"),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
