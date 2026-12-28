package eu.kanade.presentation.updates.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadAction
import eu.kanade.presentation.updates.components.CompactRowDesign
import eu.kanade.presentation.updates.components.DayPosition
import eu.kanade.presentation.updates.components.UpdateCompactChildRow
import eu.kanade.presentation.updates.components.UpdateCompactRow
import eu.kanade.presentation.updates.components.UpdateRowClicks
import eu.kanade.presentation.updates.components.UpdateRowText
import eu.kanade.presentation.updates.components.fetchTimeText
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesItem
import mihon.domain.calendar.DateGroupEntry
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Instant

/** The updates of one anime on one day as a compact row. Touching a group lists its older episodes below. */
@Composable
internal fun AnimeUpdatesCompactItem(
    group: DateGroupEntry.Item<AnimeUpdatesItem>,
    now: Instant,
    design: CompactRowDesign,
    position: DayPosition,
    selectionMode: Boolean,
    onUpdateSelected: (AnimeUpdatesItem, Boolean, Boolean, Boolean) -> Unit,
    onGroupSelected: (List<AnimeUpdatesItem>, Boolean) -> Unit,
    onClickCover: (AnimeUpdatesItem) -> Unit,
    onClickUpdate: (AnimeUpdatesItem, altPlayer: Boolean) -> Unit,
    onDownloadEpisode: (List<AnimeUpdatesItem>, EpisodeDownloadAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val newest = group.newest
    val extraCount = group.items.size - 1
    val allSelected = group.items.all { it.selected }
    // With the older ones listed below, the row stands for the newest update alone.
    val showsGroup = group.isGroup && !expanded
    val rowItems = if (showsGroup) group.items else listOf(newest)

    @Composable
    fun DownloadIndicator(item: AnimeUpdatesItem) = AnimeUpdateDownloadIndicator(
        updatesItem = item,
        onDownloadEpisode = { action: EpisodeDownloadAction -> onDownloadEpisode(listOf(item), action) }
            .takeIf { !selectionMode },
    )

    fun clicksOf(item: AnimeUpdatesItem) = UpdateRowClicks(
        onClick = {
            if (selectionMode) onUpdateSelected(item, !item.selected, true, false) else onClickUpdate(item, false)
        },
        onLongClick = { onUpdateSelected(item, !item.selected, true, true) },
    )

    UpdateCompactRow(
        cover = newest.update.coverData,
        title = newest.update.animeTitle,
        text = newest.rowText(now, seen = rowItems.all { it.update.seen }),
        selected = rowItems.all { it.selected },
        clicks = if (showsGroup) {
            UpdateRowClicks(
                onClick = { if (selectionMode) onGroupSelected(group.items, !allSelected) else expanded = true },
                onLongClick = { onGroupSelected(group.items, !allSelected) },
            )
        } else {
            clicksOf(newest)
        },
        onClickCover = { onClickCover(newest) }.takeIf { !selectionMode },
        design = design,
        position = position,
        modifier = modifier,
        extraCount = extraCount,
        extraCountText = if (group.isGroup) {
            pluralStringResource(TLMR.plurals.updates_group_more_episodes, extraCount, extraCount)
        } else {
            ""
        },
        expanded = expanded && group.isGroup,
        onToggleExpanded = { expanded = !expanded },
        downloadIndicator = { DownloadIndicator(newest) },
    ) {
        group.older.forEach { item ->
            UpdateCompactChildRow(
                design = design,
                text = item.rowText(now, seen = item.update.seen),
                selected = item.selected,
                clicks = clicksOf(item),
                downloadIndicator = { DownloadIndicator(item) },
            )
        }
    }
}

@Composable
private fun AnimeUpdatesItem.rowText(now: Instant, seen: Boolean): UpdateRowText {
    val conversion = downloadProgressProvider().takeIf { it.isConverting }
    val progress = update.watchedFraction()
    val status = when {
        conversion != null -> stringResource(TLMR.strings.download_converting_progress, conversion.percent)
        progress != null -> stringResource(TLMR.strings.updates_time_left, update.minutesLeft())
        else -> null
    }
    return UpdateRowText(
        name = update.episodeName,
        details = listOfNotNull(fetchTimeText(update.dateFetch, now), status).joinToString(" · "),
        seen = seen,
        progress = progress,
        bookmarked = update.bookmark,
        fillermarked = update.fillermark,
    )
}
