package eu.kanade.presentation.download

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.download.DownloadQueueEntry
import eu.kanade.tachiyomi.ui.download.DownloadQueueSection
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadItemState
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DragHandle
import mihon.icons.materialsymbols.rounded.MoreVert
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import sh.calvin.reorderable.rememberScroller
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.apple.AppleGroupedCard
import tachiyomi.presentation.core.apple.AppleInsetDivider
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.appleSpring
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

@Composable
fun DownloadQueueList(
    sections: List<DownloadQueueSection>,
    lazyListState: LazyListState,
    contentPadding: PaddingValues,
    onReorder: (List<DownloadQueueEntry>) -> Unit,
    onMove: (DownloadQueueEntry, toTop: Boolean) -> Unit,
    onMoveSeries: (DownloadQueueEntry, toTop: Boolean) -> Unit,
    onCancel: (DownloadQueueEntry) -> Unit,
    onCancelSeries: (DownloadQueueEntry) -> Unit,
    modifier: Modifier = Modifier,
    /** What an anime row shows, by episode id; read from Compose state so only changed rows recompose. */
    animeItemState: (episodeId: Long) -> AnimeDownloadItemState? = { null },
    onPause: ((DownloadQueueEntry) -> Unit)? = null,
    onResume: ((DownloadQueueEntry) -> Unit)? = null,
    onRetry: ((DownloadQueueEntry) -> Unit)? = null,
    onRetryWithOtherVideo: ((DownloadQueueEntry) -> Unit)? = null,
) {
    val currentAnimeItemState by rememberUpdatedState(animeItemState)
    val sectionsState = remember { sections.toMutableStateList() }
    // While a section is dragged its downloads are hidden, so it moves past whole sections
    var isSectionDragging by remember { mutableStateOf(false) }
    // While a download is dragged only its own section's rows can be swapped with it
    var draggingSectionId by remember { mutableStateOf<Long?>(null) }
    // The release animation starts from the finger, so the last dragged row stays held while it settles too
    var lastDraggedKey by remember { mutableStateOf<String?>(null) }
    val listCoordinates = remember { CoordinatesHolder() }
    val draggingSection by rememberUpdatedState(sectionsState.find { it.id == draggingSectionId })
    // Auto-scroll would otherwise carry a download held at its section's edge off screen
    val sectionScrollState = remember(lazyListState) {
        LimitedScrollableState(lazyListState) { pixels ->
            draggingSection?.let { lazyListState.limitScrollToSection(it, pixels) } ?: pixels
        }
    }
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        scrollThresholdPadding = contentPadding,
        scroller = rememberScroller(
            scrollableState = sectionScrollState,
            pixelAmountProvider = { lazyListState.layoutInfo.viewportSize.height * 0.05f },
        ),
    ) { from, to ->
        val fromKey = from.key as String
        val toKey = to.key as String
        when {
            fromKey.startsWith(SECTION_KEY) && toKey.startsWith(SECTION_KEY) -> {
                val fromIndex = sectionsState.indexOfFirst { it.key == fromKey }
                val toIndex = sectionsState.indexOfFirst { it.key == toKey }
                sectionsState.add(toIndex, sectionsState.removeAt(fromIndex))
            }

            // Downloads don't change section
            fromKey.startsWith(DOWNLOAD_KEY) && toKey.startsWith(DOWNLOAD_KEY) -> {
                val sectionIndex = sectionsState.indexOfFirst { section ->
                    section.downloads.any { it.key == fromKey }
                }
                val section = sectionsState[sectionIndex]
                val toIndex = section.downloads.indexOfFirst { it.key == toKey }
                if (toIndex != -1) {
                    val downloads = section.downloads.toMutableList()
                    val fromIndex = downloads.indexOfFirst { it.key == fromKey }
                    downloads.add(toIndex, downloads.removeAt(fromIndex))
                    sectionsState[sectionIndex] = section.copy(downloads = downloads)
                }
            }
        }
    }

    LaunchedEffect(sections, reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            sectionsState.clear()
            sectionsState.addAll(sections)
        }
    }

    val onDragStopped = {
        isSectionDragging = false
        draggingSectionId = null
        onReorder(sectionsState.flatMap { it.downloads })
    }

    val firstDownload = sectionsState.firstOrNull()?.downloads?.firstOrNull()
    val lastDownload = sectionsState.lastOrNull()?.downloads?.lastOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { listCoordinates.value = it },
        state = lazyListState,
        contentPadding = contentPadding + PaddingValues(bottom = 84.dp),
    ) {
        sectionsState.forEach { section ->
            item(key = section.key) {
                ReorderableItem(reorderableState, section.key, enabled = draggingSectionId == null) { isDragging ->
                    DownloadQueueHeader(
                        section = section,
                        isDragging = isDragging,
                        onDragStarted = { isSectionDragging = true },
                        onDragStopped = onDragStopped,
                    )
                }
            }
            if (!isSectionDragging) {
                itemsIndexed(
                    items = section.downloads,
                    key = { _, item -> item.key },
                ) { index, download ->
                    val isFirst = index == 0
                    val isLast = index == section.downloads.lastIndex
                    ReorderableItem(
                        state = reorderableState,
                        key = download.key,
                        enabled = draggingSectionId == null || draggingSectionId == section.id,
                    ) { isDragging ->
                        val shape = when {
                            isDragging -> AppleShapes.Medium
                            isFirst && isLast -> AppleShapes.Medium
                            isFirst -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                            isLast -> RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
                            else -> RectangleShape
                        }
                        DownloadQueueItem(
                            download = download,
                            animeItemState = { currentAnimeItemState(it) },
                            isDragging = isDragging,
                            cardShape = shape,
                            showBottomDivider = !isLast && !isDragging,
                            modifier = if (isDragging || download.key == lastDraggedKey) {
                                Modifier.keepInSection(
                                    lazyListState = lazyListState,
                                    listCoordinates = listCoordinates,
                                    sectionKey = section.key,
                                    lastDownloadKey = section.downloads.last().key,
                                )
                            } else {
                                Modifier
                            },
                            canMoveToTop = download != firstDownload,
                            canMoveToBottom = download != lastDownload,
                            onDragStarted = {
                                draggingSectionId = section.id
                                lastDraggedKey = download.key
                            },
                            onDragStopped = onDragStopped,
                            onMove = { toTop -> onMove(download, toTop) },
                            onMoveSeries = { toTop -> onMoveSeries(download, toTop) },
                            onCancel = { onCancel(download) },
                            onCancelSeries = { onCancelSeries(download) },
                            onPause = onPause?.let { pause -> { pause(download) } },
                            onResume = onResume?.let { resume -> { resume(download) } },
                            onRetry = onRetry?.let { retry -> { retry(download) } },
                            onRetryWithOtherVideo = onRetryWithOtherVideo?.let { retry -> { retry(download) } },
                        )
                    }
                }
            }
        }
    }
}

// Lazy list keys must fit in a Bundle
private const val SECTION_KEY = "section-"
private const val DOWNLOAD_KEY = "download-"
private val DownloadQueueSection.key get() = "$SECTION_KEY$id"
private val DownloadQueueEntry.key: String
    get() = when (this) {
        is DownloadQueueEntry.Manga -> "${DOWNLOAD_KEY}manga-${download.chapter.id}"
        is DownloadQueueEntry.Anime -> "${DOWNLOAD_KEY}anime-${download.episode.id}"
    }

private class CoordinatesHolder {
    var value: LayoutCoordinates? = null
}

/**
 * [lazyListState], with every scroll step passed through [limit] first.
 */
private class LimitedScrollableState(
    private val lazyListState: LazyListState,
    private val limit: (Float) -> Float,
) : ScrollableState by lazyListState {
    override suspend fun scroll(scrollPriority: MutatePriority, block: suspend ScrollScope.() -> Unit) {
        lazyListState.scroll(scrollPriority) {
            val scope = this
            object : ScrollScope {
                override fun scrollBy(pixels: Float) = scope.scrollBy(limit(pixels))
            }.block()
        }
    }
}

/**
 * Limits [pixels] so the list scrolls no further than the end of [section] reaching the bottom, or its header
 * reaching the top, while that edge is on screen.
 */
private fun LazyListState.limitScrollToSection(section: DownloadQueueSection, pixels: Float): Float {
    val items = layoutInfo.visibleItemsInfo
    return if (pixels > 0) {
        val last = items.firstOrNull { it.key == section.downloads.last().key } ?: return pixels
        val contentEnd = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
        pixels.coerceAtMost((last.offset + last.size - contentEnd).coerceAtLeast(0).toFloat())
    } else {
        val header = items.firstOrNull { it.key == section.key } ?: return pixels
        pixels.coerceAtLeast((header.offset).coerceAtMost(0).toFloat())
    }
}

/**
 * Stops a dragged download at the edges of its section, between the header and the section's last slot, instead of
 * letting it float over another source it can't be dropped in.
 */
@Composable
private fun Modifier.keepInSection(
    lazyListState: LazyListState,
    listCoordinates: CoordinatesHolder,
    sectionKey: String,
    lastDownloadKey: String,
): Modifier {
    var correction by remember { mutableFloatStateOf(0f) }
    return this
        // Before the correction layer, so it sees where the drag put the row
        .onGloballyPositioned { coordinates ->
            val list = listCoordinates.value?.takeIf { it.isAttached } ?: return@onGloballyPositioned
            val top = list.localPositionOf(coordinates, Offset.Zero).y
            val layoutInfo = lazyListState.layoutInfo
            val itemStart = layoutInfo.beforeContentPadding
            val header = layoutInfo.visibleItemsInfo.firstOrNull { it.key == sectionKey }
            val last = layoutInfo.visibleItemsInfo.firstOrNull { it.key == lastDownloadKey }
            val minTop = header?.let { (itemStart + it.offset + it.size).toFloat() } ?: Float.NEGATIVE_INFINITY
            val maxTop = last?.let { (itemStart + it.offset + it.size - coordinates.size.height).toFloat() }
                ?: Float.POSITIVE_INFINITY
            correction = top.coerceIn(minTop, maxOf(minTop, maxTop)) - top
        }
        .graphicsLayer { translationY = correction }
}

@Composable
private fun ReorderableCollectionItemScope.DownloadQueueHeader(
    section: DownloadQueueSection,
    isDragging: Boolean,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
) {
    val appleColors = LocalAppleColors.current
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion) 1.02f else 1f,
        animationSpec = appleSpring(response = 0.25f, damping = 1.0f),
        label = "sectionHeaderDragScale",
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 0.dp,
        label = "sectionHeaderDragElevation",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
            }
            .then(
                if (isDragging) {
                    Modifier.shadow(shadowDp, AppleShapes.Small, clip = false)
                } else {
                    Modifier
                },
            ),
        shape = AppleShapes.Small,
        color = if (isDragging) appleColors.secondaryGroupedBackground else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${section.name} (${section.downloads.size})".uppercase(),
                style = AppleTypography.caption1.tabular().copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            )
            DragHandle(onDragStarted = onDragStarted, onDragStopped = onDragStopped)
        }
    }
}

@Composable
private fun ReorderableCollectionItemScope.DownloadQueueItem(
    download: DownloadQueueEntry,
    animeItemState: (episodeId: Long) -> AnimeDownloadItemState?,
    isDragging: Boolean,
    cardShape: Shape,
    showBottomDivider: Boolean,
    canMoveToTop: Boolean,
    canMoveToBottom: Boolean,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
    onMove: (toTop: Boolean) -> Unit,
    onMoveSeries: (toTop: Boolean) -> Unit,
    onCancel: () -> Unit,
    onCancelSeries: () -> Unit,
    onPause: (() -> Unit)?,
    onResume: (() -> Unit)?,
    onRetry: (() -> Unit)?,
    onRetryWithOtherVideo: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion
    val animeState by remember(download) {
        derivedStateOf { (download as? DownloadQueueEntry.Anime)?.let { animeItemState(it.download.episode.id) } }
    }
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion) 1.02f else 1f,
        animationSpec = appleSpring(response = 0.25f, damping = 1.0f),
        label = "downloadItemDragScale",
    )
    val shadowDp by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 0.dp,
        label = "downloadItemDragElevation",
    )

    AppleGroupedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
            }
            .then(
                if (shadowDp > 0.dp) {
                    Modifier.shadow(shadowDp, cardShape, clip = false)
                } else {
                    Modifier
                },
            ),
        shape = cardShape,
        containerColor = listItemContainerColor(isDragging, appleColors),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DragHandle(onDragStarted = onDragStarted, onDragStopped = onDragStopped)
            val bodyModifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
            when (download) {
                is DownloadQueueEntry.Anime -> AnimeDownloadItemBody(
                    title = download.download.anime.title,
                    episodeName = download.download.episode.name,
                    state = animeState,
                    modifier = bodyModifier,
                )

                is DownloadQueueEntry.Manga -> MangaDownloadItemBody(download, bodyModifier)
            }
            DownloadQueueItemMenu(
                canMoveToTop = canMoveToTop,
                canMoveToBottom = canMoveToBottom,
                onMove = onMove,
                onMoveSeries = onMoveSeries,
                onCancel = onCancel,
                onCancelSeries = onCancelSeries,
                onPause = onPause.takeIf { animeState?.canBePaused == true },
                onResume = onResume.takeIf { animeState == AnimeDownloadItemState.PausedAlone },
                onRetry = onRetry.takeIf { animeState is AnimeDownloadItemState.Failed },
                onRetryWithOtherVideo = onRetryWithOtherVideo.takeIf { animeState is AnimeDownloadItemState.Failed },
            )
        }
        if (showBottomDivider) {
            AppleInsetDivider(startIndent = 48.dp)
        }
    }
}

@Composable
private fun MangaDownloadItemBody(download: DownloadQueueEntry.Manga, modifier: Modifier) {
    val appleColors = LocalAppleColors.current
    val progress by remember(download) { download.progressFlow() }.collectAsState(null)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = download.download.manga.title,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = AppleTypography.body.tabular().copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                progress?.let {
                    Text(
                        text = "${it.downloadedPages}/${it.pageCount}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = AppleTypography.caption1.tabular(),
                    )
                }
            }
            Text(
                text = download.download.chapter.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = AppleTypography.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        CircularDownloadRing(
            fraction = progress?.fraction ?: 0f,
            color = appleColors.accent,
        )
    }
}

@Composable
private fun ReorderableCollectionItemScope.DragHandle(onDragStarted: () -> Unit, onDragStopped: () -> Unit) {
    val haptics = currentAppleHaptics()

    Icon(
        imageVector = MaterialSymbols.Rounded.DragHandle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .draggableHandle(
                onDragStarted = {
                    haptics.gestureThreshold()
                    onDragStarted()
                },
                onDragStopped = {
                    haptics.lightImpact()
                    onDragStopped()
                },
            )
            .padding(8.dp),
    )
}

@Composable
private fun DownloadQueueItemMenu(
    canMoveToTop: Boolean,
    canMoveToBottom: Boolean,
    onMove: (toTop: Boolean) -> Unit,
    onMoveSeries: (toTop: Boolean) -> Unit,
    onCancel: () -> Unit,
    onCancelSeries: () -> Unit,
    onPause: (() -> Unit)?,
    onResume: (() -> Unit)?,
    onRetry: (() -> Unit)?,
    onRetryWithOtherVideo: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    val closeMenu = { expanded = false }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = closeMenu) {
            if (onPause != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(MR.strings.action_pause)) },
                    onClick = {
                        closeMenu()
                        onPause()
                    },
                )
            }
            if (onResume != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(MR.strings.action_resume)) },
                    onClick = {
                        closeMenu()
                        onResume()
                    },
                )
            }
            if (onRetry != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(MR.strings.action_retry)) },
                    onClick = {
                        closeMenu()
                        onRetry()
                    },
                )
            }
            if (onRetryWithOtherVideo != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(TLMR.strings.action_retry_with_other_video)) },
                    onClick = {
                        closeMenu()
                        onRetryWithOtherVideo()
                    },
                )
            }
            if (canMoveToTop) {
                DropdownMenuItem(
                    text = { Text(stringResource(MR.strings.action_move_to_top)) },
                    onClick = {
                        closeMenu()
                        onMove(true)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_move_to_top_all_for_series)) },
                onClick = {
                    closeMenu()
                    onMoveSeries(true)
                },
            )
            if (canMoveToBottom) {
                DropdownMenuItem(
                    text = { Text(stringResource(MR.strings.action_move_to_bottom)) },
                    onClick = {
                        closeMenu()
                        onMove(false)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_move_to_bottom_all_for_series)) },
                onClick = {
                    closeMenu()
                    onMoveSeries(false)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_cancel)) },
                onClick = {
                    closeMenu()
                    onCancel()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.cancel_all_for_series)) },
                onClick = {
                    closeMenu()
                    onCancelSeries()
                },
            )
        }
    }
}

private fun listItemContainerColor(
    isDragging: Boolean,
    appleColors: tachiyomi.presentation.core.apple.AppleColorTokens,
): Color {
    return if (isDragging) appleColors.tertiaryGroupedBackground else appleColors.secondaryGroupedBackground
}

private class PagesProgress(
    val pageCount: Int,
    val downloadedPages: Int,
    val totalProgress: Int,
) {
    val fraction = if (pageCount == 0) 0f else totalProgress / (pageCount * 100f)
}

/**
 * Progress of the pages of this download, or null until its pages are known.
 */
private fun DownloadQueueEntry.Manga.progressFlow() = download.pagesFlow.flatMapLatest { pages ->
    when {
        pages == null -> flowOf(null)

        pages.isEmpty() -> flowOf(PagesProgress(pageCount = 0, downloadedPages = 0, totalProgress = 0))

        else -> combine(pages.map { page -> combine(page.statusFlow, page.progressFlow, ::Pair) }) { states ->
            PagesProgress(
                pageCount = pages.size,
                downloadedPages = states.count { (status, _) -> status == Page.State.READY },
                totalProgress = states.sumOf { (_, progress) -> progress },
            )
        }
    }
}
