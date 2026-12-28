package eu.kanade.presentation.updates.anime

import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadAction
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadIndicator
import eu.kanade.presentation.updates.components.UpdateFeatureCard
import eu.kanade.presentation.updates.components.UpdateFeatureSize
import eu.kanade.presentation.updates.components.UpdateGridCard
import eu.kanade.presentation.updates.components.fetchTimeText
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesItem
import mihon.app.di.appGraph
import mihon.domain.calendar.DateGroupEntry
import mihon.domain.calendar.UpdateCardSlot
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.updates.anime.model.AnimeUpdatesWithRelations
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Instant

/** The key that identifies one update in the grid. */
internal fun animeUpdateKey(item: AnimeUpdatesItem) = "${item.update.animeId}-${item.update.episodeId}"

/**
 * Draws the updates of one anime on one day: the newest entry of the list as the hero card, the others as
 * grid cards. A group of several episodes shows the newest one and counts the rest.
 */
@Composable
internal fun LazyGridItemScope.AnimeUpdatesUiItem(
    group: DateGroupEntry.Item<AnimeUpdatesItem>,
    now: Instant,
    slot: UpdateCardSlot,
    selectionMode: Boolean,
    onUpdateSelected: (AnimeUpdatesItem, Boolean, Boolean, Boolean) -> Unit,
    onGroupSelected: (List<AnimeUpdatesItem>, Boolean) -> Unit,
    onClickCover: (AnimeUpdatesItem) -> Unit,
    onClickUpdate: (AnimeUpdatesItem, altPlayer: Boolean) -> Unit,
    onDownloadEpisode: (List<AnimeUpdatesItem>, EpisodeDownloadAction) -> Unit,
) {
    val updatesItem = group.newest
    val update = updatesItem.update
    val selected = group.items.all { it.selected }
    val seen = group.items.all { it.update.seen }
    val onClick = when {
        group.isGroup && selectionMode -> {
            { onGroupSelected(group.items, !selected) }
        }

        group.isGroup -> {
            { onClickCover(updatesItem) }
        }

        selectionMode -> {
            { onUpdateSelected(updatesItem, !updatesItem.selected, true, false) }
        }

        else -> {
            { onClickUpdate(updatesItem, false) }
        }
    }
    val onLongClick = if (group.isGroup) {
        { onGroupSelected(group.items, !selected) }
    } else {
        { onUpdateSelected(updatesItem, !updatesItem.selected, true, true) }
    }
    val onClickTitle = { onClickCover(updatesItem) }.takeIf { !selectionMode }
    val progress = update.watchedFraction().takeIf { !group.isGroup }
    val conversion = updatesItem.downloadProgressProvider().takeIf { it.isConverting && !group.isGroup }
    val progressText = if (conversion != null) {
        stringResource(TLMR.strings.download_converting_progress, conversion.percent)
    } else {
        progress?.let { stringResource(TLMR.strings.updates_time_left, update.minutesLeft()) }
    }
    val downloadIndicator: (@Composable () -> Unit)? = if (group.isGroup) {
        null
    } else {
        {
            AnimeUpdateDownloadIndicator(
                updatesItem = updatesItem,
                onDownloadEpisode = { action: EpisodeDownloadAction ->
                    onDownloadEpisode(listOf(updatesItem), action)
                }.takeIf { !selectionMode },
            )
        }
    }
    val extraCount = group.items.size - 1
    val extraCountText = if (group.isGroup) {
        pluralStringResource(TLMR.plurals.updates_group_more_episodes, extraCount, extraCount)
    } else {
        ""
    }
    val fetchTime = fetchTimeText(update.dateFetch, now)
    val seenText = stringResource(TLMR.strings.updates_seen_badge)

    val featureSize = when (slot) {
        UpdateCardSlot.HERO, UpdateCardSlot.LONE_HERO -> UpdateFeatureSize.HERO
        UpdateCardSlot.WIDE -> UpdateFeatureSize.WIDE
        UpdateCardSlot.TILE -> null
    }

    if (featureSize != null) {
        UpdateFeatureCard(
            size = featureSize,
            cover = update.coverData,
            title = update.animeTitle,
            subtitle = update.episodeName,
            progressText = progressText,
            fetchTime = fetchTime,
            seen = seen,
            seenText = seenText,
            selected = selected,
            progress = progress,
            onClick = onClick,
            onLongClick = onLongClick,
            onClickTitle = onClickTitle,
            modifier = Modifier.animateItem(),
            extraCount = extraCount,
            extraCountText = extraCountText,
            downloadIndicator = downloadIndicator,
        )
    } else {
        UpdateGridCard(
            cover = update.coverData,
            title = update.animeTitle,
            subtitle = update.episodeName,
            progressText = progressText,
            fetchTime = fetchTime,
            seen = seen,
            seenText = seenText,
            selected = selected,
            progress = progress,
            bookmarked = update.bookmark,
            fillermarked = update.fillermark,
            onClick = onClick,
            onLongClick = onLongClick,
            onClickTitle = onClickTitle,
            modifier = Modifier.animateItem(),
            extraCount = extraCount,
            extraCountText = extraCountText,
            downloadIndicator = downloadIndicator,
        )
    }
}

/** How much of an unseen episode was watched, or null when it was not started. */
internal fun AnimeUpdatesWithRelations.watchedFraction(): Float? {
    if (seen || lastSecondSeen <= 0L || totalSeconds <= 0L) return null
    return (lastSecondSeen.toFloat() / totalSeconds).coerceIn(0f, 1f)
}

@Composable
internal fun AnimeUpdateDownloadIndicator(
    updatesItem: AnimeUpdatesItem,
    onDownloadEpisode: ((EpisodeDownloadAction) -> Unit)?,
) {
    val update = updatesItem.update
// AM (FILE_SIZE) -->
    val context = LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val downloadState = updatesItem.downloadStateProvider()
    val showFileSize = appGraph.storagePreferences.showEpisodeFileSize.get()
    // Keyed on the download state: a deleted or re-downloaded episode has a different file
    var fileSizeAsync: Long? by remember(update.episodeId, downloadState) {
        mutableStateOf(updatesItem.fileSize)
    }
    if (downloadState == AnimeDownload.State.DOWNLOADED && showFileSize && fileSizeAsync == null) {
        LaunchedEffect(update, Unit) {
            fileSizeAsync = withIOContext {
                appGraph.animeDownloadProvider.getEpisodeFileSize(
                    update.episodeName,
                    update.episodeUrl,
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

    EpisodeDownloadIndicator(
        enabled = onDownloadEpisode != null,
        downloadStateProvider = updatesItem.downloadStateProvider,
        downloadProgressProvider = updatesItem.downloadProgressProvider,
        onClick = { onDownloadEpisode?.invoke(it) },
        // AM (FILE_SIZE) -->
        fileSize = fileSizeAsync.takeIf { showFileSize },
        // <-- AM (FILE_SIZE)
    )
}

/** Whole minutes left in a started episode, at least 1 so a nearly finished one still reads as pending. */
internal fun AnimeUpdatesWithRelations.minutesLeft(): Int =
    ((totalSeconds - lastSecondSeen).coerceAtLeast(0L) / 60_000L).toInt().coerceAtLeast(1)
