package eu.kanade.presentation.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.HeroSource
import com.animetail.desktop.core.HomeMediaFilter
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.track.AniListMediaItem
import com.animetail.desktop.track.TmdbMediaItem
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

@Composable
fun DesktopHorizontalCarousel(
    scrollStepPx: Float = 420f,
    content: LazyListScope.() -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val canScrollBackward by remember { derivedStateOf { rowState.canScrollBackward } }
    val canScrollForward by remember { derivedStateOf { rowState.canScrollForward } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interaction),
    ) {
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        AnimatedVisibility(
            visible = canScrollBackward && isHovered,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                IconButton(
                    onClick = { scope.launch { rowState.animateScrollBy(-scrollStepPx) } },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = tr("desktop_scroll_left"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = canScrollForward && isHovered,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                IconButton(
                    onClick = { scope.launch { rowState.animateScrollBy(scrollStepPx) } },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = tr("desktop_scroll_right"),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun HeroCarousel(
    items: List<HeroFeedItem>,
    autoScroll: Boolean,
    onOpen: (HeroFeedItem) -> Unit,
) {
    var index by remember(items.size) { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) }
    val safeIndex = index.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val current = items[safeIndex]
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val heroFormat = current.format

    val kenBurnsScale = remember { Animatable(1.0f) }
    val progress = remember { Animatable(0f) }
    val slideDurationMs = 3000

    LaunchedEffect(safeIndex, items.size) {
        kenBurnsScale.snapTo(1.0f)
        kenBurnsScale.animateTo(
            targetValue = 1.07f,
            animationSpec = tween(durationMillis = slideDurationMs + 800, easing = LinearEasing),
        )
    }

    LaunchedEffect(safeIndex, items.size, autoScroll) {
        progress.snapTo(0f)
        if (!autoScroll || items.size <= 1) {
            return@LaunchedEffect
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = slideDurationMs, easing = LinearEasing),
        )
        slideDirection = 1
        index = (safeIndex + 1) % items.size
    }

    val borderColor by animateColorAsState(
        targetValue = if (isHovered) heroFormat.color.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(250),
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(320.dp)
            .hoverable(interaction),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(width = 1.dp, color = borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 14.dp else 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = current,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                modifier = Modifier.fillMaxSize(),
            ) { item ->
                val bgUrl = item.backdropUrl ?: item.coverUrl
                if (!bgUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = bgUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = kenBurnsScale.value
                                scaleX = s
                                scaleY = s
                            },
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
                }
            }
            // Dual cinema scrim: horizontal left-to-right + vertical bottom vignette
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 0.88f),
                        0.45f to Color.Black.copy(alpha = 0.56f),
                        0.78f to Color.Black.copy(alpha = 0.16f),
                        1.0f to Color.Black.copy(alpha = 0.08f),
                    ),
                ),
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.18f),
                        0.45f to Color.Black.copy(alpha = 0.15f),
                        0.75f to Color.Black.copy(alpha = 0.68f),
                        1.0f to Color.Black.copy(alpha = 0.94f),
                    ),
                ),
            )

            if (items.size > 1) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.indices.forEach { i ->
                            val dotWidth by animateDpAsState(
                                targetValue = if (i == safeIndex) 18.dp else 6.dp,
                                animationSpec = tween(280, easing = FastOutSlowInEasing),
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (i == safeIndex) COLOR_GOLD else Color.White.copy(alpha = 0.45f),
                                animationSpec = tween(280),
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = dotWidth, height = 6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(dotColor)
                                    .clickable {
                                        slideDirection = if (i >= safeIndex) 1 else -1
                                        index = i
                                    },
                            )
                        }
                    }
                }
            }

            val textSidePadding = if (items.size > 1) 66.dp else 24.dp
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val dir = slideDirection
                    (
                        fadeIn(tween(380, delayMillis = 80)) +
                            slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { full ->
                                dir * (full / 12)
                            }
                        ) togetherWith
                        (
                            fadeOut(tween(220)) +
                                slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { full ->
                                    -dir * (full / 16)
                                }
                            )
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.76f)
                    .padding(start = textSidePadding, end = 24.dp, top = 24.dp, bottom = 26.dp),
            ) { current ->
                val itemFormat = current.format
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MediaFormatBadge(format = itemFormat)
                        Surface(
                            color = COLOR_GOLD,
                            contentColor = Color.Black,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = stringRes("label_featured", "FEATURED"),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                        if (!current.ratingText.isNullOrBlank()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = COLOR_GOLD,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = current.ratingText,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 29.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!current.description.isNullOrBlank()) {
                        Text(
                            text = current.description,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onOpen(current) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = itemFormat.color,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = if (current.mediaType == MediaType.MANGA) {
                                Icons.AutoMirrored.Filled.MenuBook
                            } else {
                                Icons.Default.PlayArrow
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                current.libraryEntry == null -> stringRes("action_open_in_browser", "Open")
                                else -> tr("desktop_resume")
                            },
                        )
                    }
                }
            }

            if (autoScroll && items.size > 1) {
                LinearProgressIndicator(
                    progress = { progress.value },
                    color = heroFormat.color.copy(alpha = 0.9f),
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter),
                )
            }

            if (items.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = if (isHovered) 0.72f else 0.40f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (isHovered) 0.25f else 0.12f)),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp),
                ) {
                    IconButton(
                        onClick = {
                            slideDirection = -1
                            index = (safeIndex - 1 + items.size) % items.size
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = tr("desktop_scroll_left"),
                            tint = Color.White,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = if (isHovered) 0.72f else 0.40f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (isHovered) 0.25f else 0.12f)),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp),
                ) {
                    IconButton(
                        onClick = {
                            slideDirection = 1
                            index = (safeIndex + 1) % items.size
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = tr("desktop_scroll_right"),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}
