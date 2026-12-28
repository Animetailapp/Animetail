package eu.kanade.presentation.updates.anime

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.entries.anime.components.EpisodeConversionText
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadAction
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadIndicator
import eu.kanade.presentation.entries.components.DotSeparatorText
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.updates.UpdatesDateSection
import eu.kanade.presentation.updates.UpdatesStickyDateHeader
import eu.kanade.presentation.updates.updatesGroupedShape
import eu.kanade.presentation.util.relativeTimeSpanString
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.anime.model.EpisodeDownloadProgress
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesItem
import kotlinx.datetime.LocalDate
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.updates.anime.model.AnimeUpdatesWithRelations
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.apple.AppleGroupedCard
import tachiyomi.presentation.core.apple.AppleInsetDivider
import tachiyomi.presentation.core.apple.AppleShapes
import tachiyomi.presentation.core.apple.AppleTypography
import tachiyomi.presentation.core.apple.AppleTypography.tabular
import tachiyomi.presentation.core.apple.LocalAppleColors
import tachiyomi.presentation.core.apple.applePressable
import tachiyomi.presentation.core.apple.currentAppleHaptics
import tachiyomi.presentation.core.components.Scroller.STICKY_HEADER_KEY_PREFIX
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import java.util.concurrent.TimeUnit

internal fun LazyListScope.animeUpdatesLastUpdatedItem(
    lastUpdated: Long,
) {
    item(key = "animeUpdates-lastUpdated") {
        Box(
            modifier = Modifier
                .animateItem(fadeInSpec = null, fadeOutSpec = null)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(MR.strings.updates_last_update_info, relativeTimeSpanString(lastUpdated)),
                style = AppleTypography.footnote.tabular(),
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun groupAnimeUpdatesByDate(
    uiModels: List<AnimeUpdatesUiModel>,
): List<UpdatesDateSection<AnimeUpdatesItem>> {
    val sections = mutableListOf<UpdatesDateSection<AnimeUpdatesItem>>()
    var currentDate: LocalDate? = null
    var currentItems = mutableListOf<AnimeUpdatesItem>()

    for (model in uiModels) {
        when (model) {
            is AnimeUpdatesUiModel.Header -> {
                if (currentItems.isNotEmpty()) {
                    sections.add(UpdatesDateSection(currentDate, currentItems))
                    currentItems = mutableListOf()
                }
                currentDate = model.date
            }

            is AnimeUpdatesUiModel.Item -> {
                currentItems.add(model.item)
            }
        }
    }
    if (currentItems.isNotEmpty()) {
        sections.add(UpdatesDateSection(currentDate, currentItems))
    }
    return sections
}

internal fun LazyListScope.animeUpdatesUiItems(
    sections: List<UpdatesDateSection<AnimeUpdatesItem>>,
    selectionMode: Boolean,
    showEpisodeFileSize: Boolean,
    onUpdateSelected: (AnimeUpdatesItem, Boolean, Boolean, Boolean) -> Unit,
    onClickCover: (AnimeUpdatesItem) -> Unit,
    onClickUpdate: (AnimeUpdatesItem, altPlayer: Boolean) -> Unit,
    onDownloadEpisode: (List<AnimeUpdatesItem>, EpisodeDownloadAction) -> Unit,
) {
    sections.forEach { section ->
        if (section.date != null) {
            stickyHeader(
                key = "${STICKY_HEADER_KEY_PREFIX}animeUpdatesHeader-${section.date}",
                contentType = "header",
            ) {
                UpdatesStickyDateHeader(
                    modifier = Modifier.animateItem(),
                    text = relativeDateText(section.date),
                )
            }
        }

        itemsIndexed(
            items = section.items,
            contentType = { _, _ -> "item" },
            key = { _, item -> "animeUpdates-${item.update.animeId}-${item.update.episodeId}" },
        ) { index, updatesItem ->
            val isFirst = index == 0
            val isLast = index == section.items.lastIndex
            val appleColors = LocalAppleColors.current
            val cardShape = updatesGroupedShape(isFirst = isFirst, isLast = isLast)
            val selectedColor = if (updatesItem.selected) {
                appleColors.accent.copy(alpha = if (appleColors.isDark) 0.22f else 0.14f)
            } else {
                null
            }

            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .then(if (isLast) Modifier.padding(bottom = 12.dp) else Modifier),
            ) {
                AppleGroupedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    containerColor = selectedColor,
                ) {
                    AnimeUpdatesUiItem(
                        update = updatesItem.update,
                        watchProgress = updatesItem.update.lastSecondSeen
                            .takeIf { !updatesItem.update.seen && it > 0L }
                            ?.let {
                                stringResource(
                                    AYMR.strings.episode_progress,
                                    formatProgress(it),
                                    formatProgress(updatesItem.update.totalSeconds),
                                )
                            },
                        onLongClick = {
                            onUpdateSelected(updatesItem, !updatesItem.selected, true, true)
                        },
                        onClick = {
                            when {
                                selectionMode -> onUpdateSelected(
                                    updatesItem,
                                    !updatesItem.selected,
                                    true,
                                    false,
                                )

                                else -> onClickUpdate(updatesItem, false)
                            }
                        },
                        onClickCover = { onClickCover(updatesItem) }.takeIf { !selectionMode },
                        onDownloadEpisode = { action: EpisodeDownloadAction ->
                            onDownloadEpisode(listOf(updatesItem), action)
                        }.takeIf { !selectionMode },
                        downloadStateProvider = updatesItem.downloadStateProvider,
                        downloadProgressProvider = updatesItem.downloadProgressProvider,
                        // AM (FILE_SIZE) -->
                        updatesItem = updatesItem,
                        showEpisodeFileSize = showEpisodeFileSize,
                        // <-- AM (FILE_SIZE)
                    )
                    if (!isLast) {
                        AppleInsetDivider(startIndent = 72.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeUpdatesUiItem(
    update: AnimeUpdatesWithRelations,
    watchProgress: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClickCover: (() -> Unit)?,
    onDownloadEpisode: ((EpisodeDownloadAction) -> Unit)?,
    // Download Indicator
    downloadStateProvider: () -> AnimeDownload.State,
    downloadProgressProvider: () -> EpisodeDownloadProgress,
    // AM (FILE_SIZE) -->
    updatesItem: AnimeUpdatesItem,
    showEpisodeFileSize: Boolean,
    // <-- AM (FILE_SIZE)
    modifier: Modifier = Modifier,
) {
    val appleColors = LocalAppleColors.current
    val haptics = currentAppleHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val textAlpha = if (update.seen) DISABLED_ALPHA else 1f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .applePressable(
                pressedScale = 0.985f,
                interactionSource = interactionSource,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.lightImpact()
                    onClick()
                },
                onLongClick = {
                    haptics.contextClick()
                    onLongClick()
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCover.Square(
            modifier = Modifier
                .size(48.dp)
                .then(
                    if (onClickCover != null) {
                        Modifier.applePressable(pressedScale = 0.92f)
                    } else {
                        Modifier
                    },
                ),
            data = update.coverData,
            shape = AppleShapes.Small,
            onClick = onClickCover,
        )
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = update.animeTitle,
                maxLines = 1,
                style = AppleTypography.headline,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                overflow = TextOverflow.Ellipsis,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!update.seen) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(appleColors.accent),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                if (update.bookmark) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                        contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                        modifier = Modifier.size(14.dp),
                        tint = appleColors.accent,
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                if (update.fillermark) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Label,
                        contentDescription = stringResource(AYMR.strings.action_filter_fillermarked),
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                Text(
                    text = update.episodeName,
                    maxLines = 1,
                    style = AppleTypography.subheadline.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha),
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f, fill = false),
                )
                if (watchProgress != null) {
                    DotSeparatorText()
                    Text(
                        text = watchProgress,
                        maxLines = 1,
                        style = AppleTypography.footnote.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DISABLED_ALPHA),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // AM (FILE_SIZE) -->
        val context = androidx.compose.ui.platform.LocalContext.current
        val appGraph = remember(context) { context.appGraph }
        val downloadState = downloadStateProvider()
        // Keyed on the download state: a deleted or re-downloaded episode has a different file
        var fileSizeAsync: Long? by remember(update.episodeId, downloadState) {
            mutableStateOf(updatesItem.fileSize)
        }
        if (downloadState == AnimeDownload.State.DOWNLOADED &&
            showEpisodeFileSize &&
            fileSizeAsync == null
        ) {
            LaunchedEffect(update, Unit) {
                fileSizeAsync = withIOContext {
                    appGraph.animeDownloadProvider.getEpisodeFileSize(
                        update.episodeName,
                        null,
                        update.scanlator,
                        // AM (CUSTOM_INFORMATION) -->
                        update.animeTitle,
                        // <-- AM (CUSTOM_INFORMATION)
                        appGraph.animeSourceManager.getOrStub(update.sourceId),
                    )
                }
                updatesItem.fileSize = fileSizeAsync
            }
        }
        // <-- AM (FILE_SIZE)

        EpisodeConversionText(downloadProgressProvider)
        EpisodeDownloadIndicator(
            enabled = onDownloadEpisode != null,
            modifier = Modifier.padding(start = 4.dp),
            downloadStateProvider = downloadStateProvider,
            downloadProgressProvider = downloadProgressProvider,
            onClick = { onDownloadEpisode?.invoke(it) },
            // AM (FILE_SIZE) -->
            fileSize = fileSizeAsync.takeIf { showEpisodeFileSize },
            // <-- AM (FILE_SIZE)
        )
    }
}

private fun formatProgress(milliseconds: Long): String {
    return if (milliseconds > 3600000L) {
        String.format(
            "%d:%02d:%02d",
            TimeUnit.MILLISECONDS.toHours(milliseconds),
            TimeUnit.MILLISECONDS.toMinutes(milliseconds) -
                TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(milliseconds)),
            TimeUnit.MILLISECONDS.toSeconds(milliseconds) -
                TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(milliseconds)),
        )
    } else {
        String.format(
            "%d:%02d",
            TimeUnit.MILLISECONDS.toMinutes(milliseconds),
            TimeUnit.MILLISECONDS.toSeconds(milliseconds) -
                TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(milliseconds)),
        )
    }
}
