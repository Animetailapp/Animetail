package eu.kanade.presentation.entries.anime.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.outlined.LabelOff
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.request.ImageRequest
import coil3.request.crossfade
import eu.kanade.presentation.entries.components.DotSeparatorText
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.anime.model.EpisodeDownloadProgress
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.BookmarkRemove
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Done
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.FileDownloadOff
import mihon.icons.materialsymbols.rounded.RemoveDone
import mihon.icons.materialsymbols.rounded.Schedule
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.AppleGroupedCard
import tachiyomi.presentation.core.apple.AppleInsetDivider
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.appleSpring
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.apple.project
import tachiyomi.presentation.core.apple.rubberband
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.SECONDARY_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.secondaryItemAlpha
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

@Composable
fun AnimeEpisodeListItem(
    title: String,
    date: String?,
    watchProgress: String?,
    scanlator: String?,
    summary: String?,
    previewUrl: String?,
    seen: Boolean,
    bookmark: Boolean,
    fillermark: Boolean,
    selected: Boolean,
    isAnyEpisodeSelected: Boolean,
    downloadIndicatorEnabled: Boolean,
    downloadStateProvider: () -> AnimeDownload.State,
    downloadProgressProvider: () -> EpisodeDownloadProgress,
    episodeSwipeStartAction: LibraryPreferences.EpisodeSwipeAction,
    episodeSwipeEndAction: LibraryPreferences.EpisodeSwipeAction,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    onDownloadClick: ((EpisodeDownloadAction) -> Unit)?,
    onEpisodeSwipe: (LibraryPreferences.EpisodeSwipeAction) -> Unit,
    // AM (FILE_SIZE) -->
    fileSize: Long?,
    // <-- AM (FILE_SIZE)
    modifier: Modifier = Modifier,
    isFirstInGroup: Boolean = true,
    isLastInGroup: Boolean = true,
) {
    val appleColors = LocalAppleColors.current
    val accessibility = LocalAppleAccessibility.current
    val reduceMotion = accessibility.reduceMotion
    val haptics = currentAppleHaptics()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val downloadState = downloadStateProvider()
    val startAction = rememberEpisodeSwipeAction(
        action = episodeSwipeStartAction,
        seen = seen,
        bookmark = bookmark,
        fillermark = fillermark,
        downloadState = downloadState,
        onSwipe = { onEpisodeSwipe(episodeSwipeStartAction) },
    )
    val endAction = rememberEpisodeSwipeAction(
        action = episodeSwipeEndAction,
        seen = seen,
        bookmark = bookmark,
        fillermark = fillermark,
        downloadState = downloadState,
        onSwipe = { onEpisodeSwipe(episodeSwipeEndAction) },
    )

    val topRadius = if (isFirstInGroup) 14.dp else 0.dp
    val bottomRadius = if (isLastInGroup) 14.dp else 0.dp
    val groupShape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )

    val baseRowColor = if (selected) {
        appleColors.accent.copy(alpha = 0.14f).compositeOver(appleColors.secondaryGroupedBackground)
    } else {
        appleColors.secondaryGroupedBackground
    }

    val swipeThresholdPx = with(density) { swipeActionThreshold.toPx() }
    val maxPullPx = with(density) { 104.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var thresholdReached by remember { mutableStateOf(false) }

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val rightAction = if (isRtl) endAction else startAction
    val leftAction = if (isRtl) startAction else endAction
    val latestRightAction by rememberUpdatedState(rightAction)
    val latestLeftAction by rememberUpdatedState(leftAction)
    val canSwipe = !isAnyEpisodeSelected && (startAction != null || endAction != null)

    val swipeDirection = remember {
        derivedStateOf {
            when {
                offsetX.value > 0.5f -> 1
                offsetX.value < -0.5f -> -1
                else -> 0
            }
        }
    }
    val isActivated = remember(swipeThresholdPx) {
        derivedStateOf { abs(offsetX.value) >= swipeThresholdPx }
    }

    val draggableState = rememberDraggableState { delta ->
        val nextRaw = rawDragX + delta
        rawDragX = when {
            nextRaw > 0f && latestRightAction == null -> 0f
            nextRaw < 0f && latestLeftAction == null -> 0f
            else -> nextRaw
        }
        val absRaw = abs(rawDragX)
        val visualAbs = if (absRaw <= swipeThresholdPx) {
            absRaw
        } else {
            swipeThresholdPx + rubberband(
                overshoot = absRaw - swipeThresholdPx,
                dimension = (maxPullPx - swipeThresholdPx).coerceAtLeast(1f),
            )
        }
        val visualOffset = sign(rawDragX) * visualAbs
        val nowReached = absRaw >= swipeThresholdPx
        if (nowReached && !thresholdReached) {
            haptics.gestureThreshold()
        } else if (!nowReached && thresholdReached) {
            haptics.segmentTick()
        }
        thresholdReached = nowReached
        scope.launch(start = CoroutineStart.UNDISPATCHED) { offsetX.snapTo(visualOffset) }
    }

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .clip(groupShape)
            .background(baseRowColor)
            .then(
                if (accessibility.increaseContrast) {
                    Modifier.border(0.5.dp, appleColors.separator, groupShape)
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = canSwipe,
                    onDragStarted = {
                        rawDragX = offsetX.value
                        thresholdReached = abs(offsetX.value) >= swipeThresholdPx
                    },
                    onDragStopped = { velocity ->
                        val current = offsetX.value
                        val projected = current + project(velocity, decelRate = 0.998f)
                        val rightCandidate = latestRightAction
                        val leftCandidate = latestLeftAction

                        val triggerRight = rightCandidate != null && current > 0f && (
                            (current >= swipeThresholdPx && velocity >= -300f) ||
                                projected >= swipeThresholdPx * 1.15f
                            )
                        val triggerLeft = leftCandidate != null && current < 0f && (
                            (current <= -swipeThresholdPx && velocity <= 300f) ||
                                projected <= -swipeThresholdPx * 1.15f
                            )

                        when {
                            triggerRight -> {
                                if (!thresholdReached) haptics.gestureThreshold()
                                rightCandidate!!.onSwipe()
                            }

                            triggerLeft -> {
                                if (!thresholdReached) haptics.gestureThreshold()
                                leftCandidate!!.onSwipe()
                            }
                        }

                        thresholdReached = false
                        rawDragX = 0f
                        scope.launch {
                            if (reduceMotion) {
                                offsetX.snapTo(0f)
                            } else {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    initialVelocity = velocity,
                                    animationSpec = appleSpring(response = 0.32f, damping = 0.85f),
                                )
                            }
                        }
                    },
                ),
        ) {
            val direction = swipeDirection.value
            val activeSwipe = when (direction) {
                1 -> rightAction
                -1 -> leftAction
                else -> null
            }
            if (activeSwipe != null) {
                val activated = isActivated.value
                val swipeBg by animateColorAsState(
                    targetValue = if (activated) {
                        activeSwipe.background
                    } else {
                        appleColors.tertiaryGroupedBackground
                    },
                    animationSpec = tween(durationMillis = 120),
                    label = "episodeSwipeBg",
                )
                val iconTint by animateColorAsState(
                    targetValue = if (activated) {
                        activeSwipe.iconTint
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = 120),
                    label = "episodeSwipeIconTint",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (activated && !reduceMotion) 1.18f else 0.95f,
                    animationSpec = if (reduceMotion) snap() else appleSpring(response = 0.25f, damping = 0.75f),
                    label = "episodeSwipeIconScale",
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(swipeBg)
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (direction > 0) {
                        if (isRtl) Alignment.CenterEnd else Alignment.CenterStart
                    } else {
                        if (isRtl) Alignment.CenterStart else Alignment.CenterEnd
                    },
                ) {
                    Icon(
                        imageVector = activeSwipe.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                    )
                }
            }

            val rowInteraction = remember { MutableInteractionSource() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .fillMaxWidth()
                    .background(baseRowColor)
                    .applePressable(
                        pressedScale = 0.99f,
                        interactionSource = rowInteraction,
                    )
                    .combinedClickable(
                        interactionSource = rowInteraction,
                        indication = null,
                        onClick = {
                            haptics.lightImpact()
                            onClick()
                        },
                        onLongClick = {
                            onLongClick()
                        },
                    )
                    .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            ) {
                if (previewUrl.isNullOrBlank() && summary.isNullOrBlank()) {
                    SimpleEpisodeListItemImpl(
                        title = title,
                        date = date,
                        watchProgress = watchProgress,
                        fillermark = fillermark,
                        scanlator = scanlator,
                        seen = seen,
                        bookmark = bookmark,
                        downloadIndicatorEnabled = downloadIndicatorEnabled,
                        downloadStateProvider = downloadStateProvider,
                        downloadProgressProvider = downloadProgressProvider,
                        onDownloadClick = onDownloadClick,
                        fileSize = fileSize, // AM (FILE_SIZE
                    )
                } else {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EpisodeThumbnail(previewUrl = previewUrl)

                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    val titleLines = if (previewUrl == null) 1 else 2
                                    Text(
                                        text = title,
                                        style = AppleTypography.subheadline.tabular().copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        modifier = Modifier.weight(1f),
                                        maxLines = titleLines,
                                        minLines = titleLines,
                                        overflow = TextOverflow.Ellipsis,
                                        color = LocalContentColor.current.copy(
                                            alpha = if (seen) DISABLED_ALPHA else 1f,
                                        ),
                                    )

                                    if (previewUrl == null) {
                                        BookmarkDownloadIcons(
                                            bookmark = bookmark,
                                            downloadIndicatorEnabled = downloadIndicatorEnabled,
                                            downloadStateProvider = downloadStateProvider,
                                            downloadProgressProvider = downloadProgressProvider,
                                            onDownloadClick = onDownloadClick,
                                            fileSize = fileSize, // AM (FILE_SIZE
                                        )
                                    }
                                }

                                EpisodeSummary(
                                    seen = seen,
                                    isAnyEpisodeSelected = isAnyEpisodeSelected,
                                    summary = summary,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            EpisodeInformation(
                                seen = seen,
                                date = date,
                                watchProgress = watchProgress,
                                fillermark = fillermark,
                                scanlator = scanlator,
                            )

                            if (previewUrl != null) {
                                BookmarkDownloadIcons(
                                    bookmark = bookmark,
                                    downloadIndicatorEnabled = downloadIndicatorEnabled,
                                    downloadStateProvider = downloadStateProvider,
                                    downloadProgressProvider = downloadProgressProvider,
                                    onDownloadClick = onDownloadClick,
                                    fileSize = fileSize, // AM (FILE_SIZE
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isLastInGroup) {
            AppleInsetDivider(startIndent = 16.dp)
        }
    }
}

@Composable
private fun RowScope.SimpleEpisodeListItemImpl(
    title: String,
    date: String?,
    watchProgress: String?,
    fillermark: Boolean,
    scanlator: String?,
    seen: Boolean,
    bookmark: Boolean,
    downloadIndicatorEnabled: Boolean,
    downloadStateProvider: () -> AnimeDownload.State,
    downloadProgressProvider: () -> EpisodeDownloadProgress,
    onDownloadClick: ((EpisodeDownloadAction) -> Unit)?,
    fileSize: Long?, // AM (FILE_SIZE
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(if (fillermark) 2.dp else 4.dp),
    ) {
        Text(
            text = title,
            style = AppleTypography.subheadline.tabular().copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = LocalContentColor.current.copy(alpha = if (seen) DISABLED_ALPHA else 1f),
        )

        EpisodeInformation(
            seen = seen,
            date = date,
            watchProgress = watchProgress,
            fillermark = fillermark,
            scanlator = scanlator,
        )
    }

    BookmarkDownloadIcons(
        bookmark = bookmark,
        downloadIndicatorEnabled = downloadIndicatorEnabled,
        downloadStateProvider = downloadStateProvider,
        downloadProgressProvider = downloadProgressProvider,
        onDownloadClick = onDownloadClick,
        fileSize = fileSize, // AM (FILE_SIZE
    )
}

private data class EpisodeSwipeConfig(
    val icon: ImageVector,
    val background: Color,
    val iconTint: Color,
    val onSwipe: () -> Unit,
)

@Composable
private fun rememberEpisodeSwipeAction(
    action: LibraryPreferences.EpisodeSwipeAction,
    seen: Boolean,
    bookmark: Boolean,
    fillermark: Boolean,
    downloadState: AnimeDownload.State,
    onSwipe: () -> Unit,
): EpisodeSwipeConfig? {
    val appleColors = LocalAppleColors.current
    val onAccent = MaterialTheme.colorScheme.onPrimary

    return when (action) {
        LibraryPreferences.EpisodeSwipeAction.ToggleSeen -> EpisodeSwipeConfig(
            icon = if (!seen) MaterialSymbols.Rounded.Done else MaterialSymbols.Rounded.RemoveDone,
            background = appleColors.accent,
            iconTint = onAccent,
            onSwipe = onSwipe,
        )

        LibraryPreferences.EpisodeSwipeAction.ToggleBookmark -> EpisodeSwipeConfig(
            icon = if (!bookmark) MaterialSymbols.Rounded.BookmarkAdd else MaterialSymbols.Rounded.BookmarkRemove,
            background = appleColors.accent,
            iconTint = onAccent,
            onSwipe = onSwipe,
        )

        LibraryPreferences.EpisodeSwipeAction.ToggleFillermark -> EpisodeSwipeConfig(
            icon = if (!fillermark) Icons.Outlined.NewLabel else Icons.AutoMirrored.Outlined.LabelOff,
            background = MaterialTheme.colorScheme.tertiary,
            iconTint = MaterialTheme.colorScheme.onTertiary,
            onSwipe = onSwipe,
        )

        LibraryPreferences.EpisodeSwipeAction.Download -> {
            val isDelete = downloadState == AnimeDownload.State.DOWNLOADED
            EpisodeSwipeConfig(
                icon = when (downloadState) {
                    AnimeDownload.State.NOT_DOWNLOADED,
                    AnimeDownload.State.ERROR,
                    -> MaterialSymbols.Rounded.Download

                    AnimeDownload.State.QUEUE,
                    AnimeDownload.State.DOWNLOADING,
                    -> MaterialSymbols.Rounded.FileDownloadOff

                    AnimeDownload.State.DOWNLOADED -> MaterialSymbols.Rounded.Delete
                },
                background = if (isDelete) appleColors.destructive else appleColors.accent,
                iconTint = if (isDelete) Color.White else onAccent,
                onSwipe = onSwipe,
            )
        }

        LibraryPreferences.EpisodeSwipeAction.Disabled -> null
    }
}

@Composable
fun NextEpisodeAiringListItem(
    title: String,
    date: String,
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    AppleGroupedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(
                width = 0.5.dp,
                color = appleColors.accent.copy(alpha = 0.28f),
                shape = AppleShapes.Medium,
            ),
        shape = AppleShapes.Medium,
        containerColor = appleColors.accent.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Schedule,
                contentDescription = null,
                tint = appleColors.accent,
                modifier = Modifier.size(18.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = AppleTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = date,
                    style = AppleTypography.subheadline.tabular(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = appleColors.accent,
                )
            }
        }
    }
}

private val swipeActionThreshold = 56.dp

@Composable
private fun EpisodeThumbnail(
    previewUrl: String?,
) {
    if (previewUrl != null) {
        val context = LocalContext.current
        val request = remember(context, previewUrl) {
            ImageRequest.Builder(context)
                .data(previewUrl)
                .crossfade(true)
                .build()
        }
        // Size from the row, not the screen: in the two-pane layout the episode list only gets
        // part of the screen, and a screen-based width leaves little room for the title and summary.
        ItemCover.Thumb(
            modifier = Modifier
                .fillMaxWidth(0.4f)
                .widthIn(max = 250.dp),
            shape = AppleShapes.Small,
            data = request,
        )
    }
}

@Composable
private fun EpisodeSummary(
    seen: Boolean,
    isAnyEpisodeSelected: Boolean,
    summary: String?,
) {
    var expandSummary by remember { mutableStateOf(false) }
    if (summary != null) {
        Text(
            text = summary,
            style = AppleTypography.caption1,
            maxLines = if (expandSummary) Int.MAX_VALUE else 3,
            minLines = 3,
            overflow = TextOverflow.Ellipsis,
            color = LocalContentColor.current.copy(
                alpha = if (seen) DISABLED_ALPHA else SECONDARY_ALPHA,
            ),
            modifier = Modifier
                .padding(top = 4.dp, bottom = 4.dp)
                .then(
                    if (isAnyEpisodeSelected) {
                        Modifier
                    } else {
                        Modifier.clickable { expandSummary = !expandSummary }
                    },
                ),
        )
    }
}

@Composable
private fun EpisodeInformation(
    seen: Boolean,
    date: String?,
    watchProgress: String?,
    fillermark: Boolean,
    scanlator: String?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val subtitleStyle = AppleTypography.footnote.tabular()
            .merge(color = LocalContentColor.current.copy(alpha = if (seen) DISABLED_ALPHA else SECONDARY_ALPHA))
        ProvideTextStyle(value = subtitleStyle) {
            if (fillermark) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Label,
                    contentDescription = stringResource(AYMR.strings.filler),
                    tint = MaterialTheme.colorScheme.tertiary.copy(alpha = subtitleStyle.alpha),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(14.dp),
                )
                Text(
                    text = stringResource(AYMR.strings.filler),
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = subtitleStyle.alpha),
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
            if (date != null) {
                Text(
                    text = date,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (watchProgress != null || scanlator != null) DotSeparatorText()
            }
            if (watchProgress != null) {
                Text(
                    text = watchProgress,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = LocalContentColor.current.copy(alpha = DISABLED_ALPHA),
                )
                if (scanlator != null) DotSeparatorText()
            }
            if (scanlator != null) {
                Text(
                    text = scanlator,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BookmarkDownloadIcons(
    bookmark: Boolean,
    downloadIndicatorEnabled: Boolean,
    downloadStateProvider: () -> AnimeDownload.State,
    downloadProgressProvider: () -> EpisodeDownloadProgress,
    onDownloadClick: ((EpisodeDownloadAction) -> Unit)?,
    fileSize: Long?, // AM (FILE_SIZE
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (bookmark) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                modifier = Modifier
                    .secondaryItemAlpha()
                    .padding(start = 4.dp)
                    .size(18.dp),
                tint = LocalAppleColors.current.accent,
            )
        }

        EpisodeConversionText(downloadProgressProvider)
        EpisodeDownloadIndicator(
            enabled = downloadIndicatorEnabled,
            modifier = Modifier
                .padding(start = 4.dp),
            downloadStateProvider = downloadStateProvider,
            downloadProgressProvider = downloadProgressProvider,
            onClick = { onDownloadClick?.invoke(it) },
            // AM (FILE_SIZE) -->
            fileSize = fileSize,
            // <-- AM (FILE_SIZE)
        )
    }
}

@Preview
@Composable
fun AnimeEpisodeListItemPreview() {
    AnimeEpisodeListItem(
        title = "Ep. 1 - To You, 2000 Years in the Future: The Fall of Zhiganshina (1)",
        date = "7/4/13",
        watchProgress = null,
        scanlator = null,
        summary = "As Titans continue to rampage, the townspeople gather at the inner gate. But a new Titan breaks " +
            "through and this one is unlike the others. Source: crunchyroll",
        previewUrl = null,
        seen = false,
        bookmark = false,
        fillermark = true,
        selected = false,
        isAnyEpisodeSelected = false,
        downloadIndicatorEnabled = true,
        downloadStateProvider = { AnimeDownload.State.NOT_DOWNLOADED },
        downloadProgressProvider = { EpisodeDownloadProgress() },
        episodeSwipeStartAction = LibraryPreferences.EpisodeSwipeAction.Disabled,
        episodeSwipeEndAction = LibraryPreferences.EpisodeSwipeAction.Disabled,
        onLongClick = {},
        onClick = {},
        onDownloadClick = {},
        onEpisodeSwipe = {},
        fileSize = 0L, // AM (FILE_SIZE
    )
}
