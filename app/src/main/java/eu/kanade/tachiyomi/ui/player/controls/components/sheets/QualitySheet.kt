package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.loader.VideoOptionPriority
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.AppleActivitySpinner
import tachiyomi.presentation.core.apple.AppleInsetDivider
import tachiyomi.presentation.core.apple.AppleMotion
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.LocalAppleAccessibility
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

sealed class HosterState(open val name: String) {
    data class Idle(override val name: String) : HosterState(name)
    data class Loading(override val name: String) : HosterState(name)
    data class Error(override val name: String) : HosterState(name)
    data class Ready(
        override val name: String,
        val videoList: List<Video>,
        val videoState: List<Video.State>,
    ) : HosterState(name)

    /** Whether tapping the hoster extracts it again; a hoster that returned no videos is worth retrying. */
    val canReload: Boolean
        get() = this is Idle || this is Error || (this is Ready && videoList.isEmpty())
}

/** Whether any hoster is still being extracted. */
fun List<HosterState>.anyLoading(): Boolean = any { it is HosterState.Loading }

/**
 * Names the hoster priority is edited with: the hosters, or for an extension without hosters the
 * servers named in its video titles.
 */
fun List<HosterState>.priorityNames(): List<String> {
    val placeholder = singleOrNull()?.takeIf { it.name == Hoster.NO_HOSTER_LIST } ?: return map { it.name }
    return (placeholder as? HosterState.Ready)?.videoList.orEmpty()
        .map { HosterPriority.serverName(it.videoTitle) }
        .distinctBy { it.lowercase() }
}

/** Audio and quality options of every loaded video, in the [savedOrder] first. */
fun List<HosterState>.videoOptionNames(savedOrder: List<String>): List<String> {
    val titles = filterIsInstance<HosterState.Ready>().flatMap { hoster -> hoster.videoList.map { it.videoTitle } }
    return VideoOptionPriority.optionsOf(titles).sortedBy { option ->
        savedOrder.indexOfFirst { it.equals(option, ignoreCase = true) }.takeIf { it != -1 } ?: savedOrder.size
    }
}

fun HosterState.Ready.getChangedAt(index: Int, newVideo: Video, newState: Video.State): HosterState.Ready {
    return HosterState.Ready(
        name = this.name,
        videoList = this.videoList.mapIndexed { idx, video ->
            if (idx == index) newVideo else video
        },
        videoState = this.videoState.mapIndexed { idx, state ->
            if (idx == index) newState else state
        },
    )
}

@Composable
fun QualitySheet(
    isLoadingHosters: Boolean,
    hosterState: List<HosterState>,
    expandedState: List<Boolean>,
    selectedVideoIndex: Pair<Int, Int>,
    onClickHoster: (Int) -> Unit,
    onReloadHoster: (Int) -> Unit,
    onClickVideo: (Int, Int) -> Unit,
    onDownloadVideo: (Int, Int) -> Unit,
    onCheckVideo: (Int, Int) -> Unit,
    videoDownload: VideoDownloadState?,
    onCancelDownload: () -> Unit,
    onReload: () -> Unit,
    onEditPriority: () -> Unit,
    displayHosters: Pair<Boolean, Boolean>,
    onDismissRequest: () -> Unit,
    dismissSheet: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = currentAppleHaptics()
    val reduceMotion = LocalAppleAccessibility.current.reduceMotion

    PlayerSheet(
        onDismissRequest = {
            onDismissRequest()
        },
        dismissEvent = dismissSheet,
        modifier = modifier,
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = MaterialTheme.padding.small,
                        start = MaterialTheme.padding.medium,
                        end = MaterialTheme.padding.small,
                        bottom = MaterialTheme.padding.extraSmall,
                    ),
            ) {
                Text(
                    text = stringResource(AYMR.strings.player_sheets_qualities_title),
                    style = AppleTypography.title3,
                    modifier = Modifier.weight(1f),
                )
                if (hosterState.priorityNames().isNotEmpty()) {
                    IconButton(
                        onClick = {
                            haptics.lightImpact()
                            onEditPriority()
                        },
                        enabled = !isLoadingHosters,
                        modifier = Modifier.applePressable(0.88f, enabled = !isLoadingHosters),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = stringResource(AYMR.strings.pref_hosters_priority),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.lightImpact()
                        onReload()
                    },
                    enabled = !isLoadingHosters,
                    modifier = Modifier.applePressable(0.88f, enabled = !isLoadingHosters),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(AYMR.strings.player_hoster_reload),
                    )
                }
            }

            if (videoDownload != null) {
                VideoDownloadStatus(
                    download = videoDownload,
                    onCancel = onCancelDownload,
                    modifier = Modifier.padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
                )
            }
            val canDownload = videoDownload?.isActive != true

            AnimatedVisibility(
                visible = isLoadingHosters,
                enter = if (reduceMotion) {
                    fadeIn(tween(AppleMotion.ReducedMotionFadeDurationMs))
                } else {
                    fadeIn() + slideInVertically(initialOffsetY = { it / 2 })
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(AppleMotion.ReducedMotionFadeDurationMs))
                } else {
                    fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
                },
            ) {
                Box(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(vertical = MaterialTheme.padding.medium),
                    contentAlignment = Alignment.Center,
                ) {
                    AppleActivitySpinner(modifier = Modifier.size(28.dp))
                }
            }

            val qualitySheetPadding = PaddingValues(
                bottom = MaterialTheme.padding.medium,
                start = MaterialTheme.padding.medium,
                end = MaterialTheme.padding.medium,
            )

            AnimatedVisibility(
                visible = !isLoadingHosters,
                enter = if (reduceMotion) {
                    fadeIn(tween(AppleMotion.ReducedMotionFadeDurationMs))
                } else {
                    fadeIn() + slideInVertically(initialOffsetY = { it / 2 })
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(AppleMotion.ReducedMotionFadeDurationMs))
                } else {
                    fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
                },
            ) {
                if (hosterState.size == 1 &&
                    hosterState.first().name == Hoster.NO_HOSTER_LIST &&
                    hosterState.first() is HosterState.Ready
                ) {
                    QualitySheetVideoContent(
                        videoList = (hosterState.first() as HosterState.Ready).videoList,
                        videoState = (hosterState.first() as HosterState.Ready).videoState,
                        selectedVideoIndex = selectedVideoIndex.second,
                        onClickVideo = onClickVideo,
                        onDownloadVideo = onDownloadVideo,
                        onCheckVideo = onCheckVideo,
                        downloadEnabled = canDownload,
                        modifier = modifier.padding(paddingValues = qualitySheetPadding),
                    )
                } else {
                    QualitySheetHosterContent(
                        hosterState = hosterState,
                        expandedState = expandedState,
                        selectedVideoIndex = selectedVideoIndex,
                        onClickHoster = onClickHoster,
                        onReloadHoster = onReloadHoster,
                        onClickVideo = onClickVideo,
                        onDownloadVideo = onDownloadVideo,
                        onCheckVideo = onCheckVideo,
                        downloadEnabled = canDownload,
                        displayHosters = displayHosters,
                        modifier = modifier.padding(paddingValues = qualitySheetPadding),
                    )
                }
            }
        }
    }
}

@Composable
fun QualitySheetVideoContent(
    videoList: List<Video>,
    videoState: List<Video.State>,
    selectedVideoIndex: Int,
    onClickVideo: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onDownloadVideo: ((Int, Int) -> Unit)? = null,
    onCheckVideo: ((Int, Int) -> Unit)? = null,
    downloadEnabled: Boolean = true,
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        itemsIndexed(videoList) { videoIdx, video ->
            Column {
                VideoTrack(
                    video = video,
                    videoState = videoState[videoIdx],
                    selected = selectedVideoIndex == videoIdx,
                    onClick = { onClickVideo(0, videoIdx) },
                    onDownload = onDownloadVideo?.let { { it(0, videoIdx) } },
                    onCheck = onCheckVideo?.let { { it(0, videoIdx) } },
                    downloadEnabled = downloadEnabled,
                )
                if (videoIdx < videoList.lastIndex) {
                    AppleInsetDivider(startIndent = 32.dp)
                }
            }
        }
    }
}

@Composable
fun QualitySheetHosterContent(
    hosterState: List<HosterState>,
    expandedState: List<Boolean>,
    selectedVideoIndex: Pair<Int, Int>,
    onClickHoster: (Int) -> Unit,
    onReloadHoster: (Int) -> Unit,
    onClickVideo: (Int, Int) -> Unit,
    displayHosters: Pair<Boolean, Boolean>,
    modifier: Modifier = Modifier,
    onDownloadVideo: ((Int, Int) -> Unit)? = null,
    onCheckVideo: ((Int, Int) -> Unit)? = null,
    downloadEnabled: Boolean = true,
) {
    val validHosters = hosterState.withIndex().filter { (_, state) ->
        state is HosterState.Idle ||
            state is HosterState.Loading ||
            (state is HosterState.Ready && state.videoList.isNotEmpty())
    }
    val failedHosters = hosterState.withIndex().filter { (_, state) ->
        state is HosterState.Error
    }
    val emptyHosters = hosterState.withIndex().filter { (_, state) ->
        state is HosterState.Ready && state.videoList.isEmpty()
    }

    LazyColumn(modifier = modifier.fillMaxWidth()) {
        hosterContent(
            hosters = validHosters,
            expandedState = expandedState,
            selectedVideoIndex = selectedVideoIndex,
            onClickHoster = onClickHoster,
            onReloadHoster = onReloadHoster,
            onClickVideo = onClickVideo,
            onDownloadVideo = onDownloadVideo,
            onCheckVideo = onCheckVideo,
            downloadEnabled = downloadEnabled,
        )

        if (displayHosters.first) {
            hosterContent(
                hosters = failedHosters,
                expandedState = expandedState,
                selectedVideoIndex = selectedVideoIndex,
                onClickHoster = onClickHoster,
                onReloadHoster = onReloadHoster,
                onClickVideo = onClickVideo,
                onDownloadVideo = onDownloadVideo,
                onCheckVideo = onCheckVideo,
                downloadEnabled = downloadEnabled,
            )
        }

        if (displayHosters.second) {
            hosterContent(
                hosters = emptyHosters,
                expandedState = expandedState,
                selectedVideoIndex = selectedVideoIndex,
                onClickHoster = onClickHoster,
                onReloadHoster = onReloadHoster,
                onClickVideo = onClickVideo,
                onDownloadVideo = onDownloadVideo,
                onCheckVideo = onCheckVideo,
                downloadEnabled = downloadEnabled,
            )
        }
    }
}

internal fun LazyListScope.hosterContent(
    hosters: List<IndexedValue<HosterState>>,
    expandedState: List<Boolean>,
    selectedVideoIndex: Pair<Int, Int>,
    onClickHoster: (Int) -> Unit,
    onReloadHoster: (Int) -> Unit,
    onClickVideo: (Int, Int) -> Unit,
    onDownloadVideo: ((Int, Int) -> Unit)? = null,
    onCheckVideo: ((Int, Int) -> Unit)? = null,
    downloadEnabled: Boolean = true,
) {
    hosters.forEach { (hosterIdx, hoster) ->
        val isExpanded = expandedState.getOrNull(hosterIdx) ?: false

        item {
            // Most hosters hold a single video, so a header plus one child row would only repeat it.
            if (hoster is HosterState.Ready && hoster.videoList.size == 1) {
                VideoTrack(
                    video = hoster.videoList.first(),
                    videoState = hoster.videoState.first(),
                    selected = selectedVideoIndex == Pair(hosterIdx, 0),
                    onClick = { onClickVideo(hosterIdx, 0) },
                    onDownload = onDownloadVideo?.let { { it(hosterIdx, 0) } },
                    onCheck = onCheckVideo?.let { { it(hosterIdx, 0) } },
                    downloadEnabled = downloadEnabled,
                    hosterName = hoster.name,
                )
                return@item
            }

            HosterTrack(
                hoster = hoster,
                selected = selectedVideoIndex.first == hosterIdx,
                isExpanded = isExpanded,
                onClick = { onClickHoster(hosterIdx) },
                onReload = { onReloadHoster(hosterIdx) },
            )

            AnimatedVisibility(
                visible = hoster is HosterState.Ready && isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                (hoster as? HosterState.Ready)?.let {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = MaterialTheme.padding.medium),
                    ) {
                        it.videoList.forEachIndexed { videoIdx, video ->
                            VideoTrack(
                                video = video,
                                videoState = hoster.videoState[videoIdx],
                                selected = selectedVideoIndex == Pair(hosterIdx, videoIdx),
                                onClick = { onClickVideo(hosterIdx, videoIdx) },
                                onDownload = onDownloadVideo?.let { { it(hosterIdx, videoIdx) } },
                                onCheck = onCheckVideo?.let { { it(hosterIdx, videoIdx) } },
                                downloadEnabled = downloadEnabled,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HosterTrack(
    hoster: HosterState,
    selected: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onReload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    // Same layout as a single-video row so names and state icons line up.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .applePressable(
                pressedScale = 0.98f,
                interactionSource = interactionSource,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.lightImpact()
                    onClick()
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            when (hoster) {
                is HosterState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )

                is HosterState.Error -> Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )

                is HosterState.Idle, is HosterState.Ready -> {}
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = MaterialTheme.padding.extraSmall),
        ) {
            Text(
                text = hoster.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val status = when (hoster) {
                is HosterState.Idle -> stringResource(AYMR.strings.player_hoster_tap_to_load)

                is HosterState.Error -> stringResource(AYMR.strings.player_hoster_failed)

                is HosterState.Loading -> null

                is HosterState.Ready -> pluralStringResource(
                    AYMR.plurals.hoster_video_count,
                    hoster.videoList.size,
                    hoster.videoList.size,
                )
            }
            if (status != null) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (hoster.canReload) {
            IconButton(onClick = onReload) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(AYMR.strings.player_hoster_reload),
                )
            }
        } else if (hoster is HosterState.Ready) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * A playable video. With [hosterName] it stands for a whole single-video hoster and shows the
 * hoster name above the video title.
 */
@Composable
fun VideoTrack(
    video: Video,
    videoState: Video.State,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDownload: (() -> Unit)? = null,
    onCheck: (() -> Unit)? = null,
    downloadEnabled: Boolean = true,
    hosterName: String? = null,
) {
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val failed = videoState == Video.State.ERROR
    val titleColor = when {
        selected -> MaterialTheme.colorScheme.primary
        failed -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (hosterName != null) 56.dp else 48.dp)
            .applePressable(
                pressedScale = 0.98f,
                interactionSource = interactionSource,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.segmentTick()
                    onClick()
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        VideoStateIcon(videoState = videoState, selected = selected)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = MaterialTheme.padding.extraSmall),
        ) {
            Text(
                text = hosterName ?: video.videoTitle,
                style = if (hosterName !=
                    null
                ) {
                    MaterialTheme.typography.titleSmall
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                fontWeight = if (selected) FontWeight.SemiBold else null,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (hosterName != null) {
                Text(
                    text = video.videoTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (failed && onCheck != null) {
            IconButton(onClick = onCheck) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(AYMR.strings.player_hoster_reload),
                )
            }
        }

        if (onDownload != null) {
            IconButton(onClick = onDownload, enabled = downloadEnabled) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = stringResource(MR.strings.action_download),
                )
            }
        }
    }
}

@Composable
private fun VideoStateIcon(
    videoState: Video.State,
    selected: Boolean,
) {
    Box(
        modifier = Modifier.size(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            videoState == Video.State.LOAD_VIDEO -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
            )

            videoState == Video.State.ERROR -> Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )

            selected -> Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
