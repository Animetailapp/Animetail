package eu.kanade.presentation.updates.manga

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.manga.components.ChapterDownloadAction
import eu.kanade.presentation.entries.manga.components.ChapterDownloadIndicator
import eu.kanade.presentation.updates.components.CompactRowDesign
import eu.kanade.presentation.updates.components.DayPosition
import eu.kanade.presentation.updates.components.UpdateCompactChildRow
import eu.kanade.presentation.updates.components.UpdateCompactRow
import eu.kanade.presentation.updates.components.UpdateRowClicks
import eu.kanade.presentation.updates.components.UpdateRowText
import eu.kanade.presentation.updates.components.fetchTimeText
import eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesItem
import mihon.domain.calendar.DateGroupEntry
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Instant

/** The updates of one manga on one day as a compact row. Touching a group lists its older chapters below. */
@Composable
internal fun MangaUpdatesCompactItem(
    group: DateGroupEntry.Item<MangaUpdatesItem>,
    now: Instant,
    design: CompactRowDesign,
    position: DayPosition,
    selectionMode: Boolean,
    onUpdateSelected: (MangaUpdatesItem, Boolean, Boolean) -> Unit,
    onGroupSelected: (List<MangaUpdatesItem>, Boolean) -> Unit,
    onClickCover: (MangaUpdatesItem) -> Unit,
    onClickUpdate: (MangaUpdatesItem) -> Unit,
    onDownloadChapter: (List<MangaUpdatesItem>, ChapterDownloadAction) -> Unit,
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
    fun DownloadIndicator(item: MangaUpdatesItem) = ChapterDownloadIndicator(
        enabled = !selectionMode,
        downloadStateProvider = item.downloadStateProvider,
        downloadProgressProvider = item.downloadProgressProvider,
        onClick = { onDownloadChapter(listOf(item), it) },
    )

    fun clicksOf(item: MangaUpdatesItem) = UpdateRowClicks(
        onClick = { if (selectionMode) onUpdateSelected(item, !item.selected, false) else onClickUpdate(item) },
        onLongClick = { onUpdateSelected(item, !item.selected, true) },
    )

    UpdateCompactRow(
        cover = newest.update.coverData,
        title = newest.update.mangaTitle,
        text = newest.rowText(now, read = rowItems.all { it.update.read }),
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
            pluralStringResource(TLMR.plurals.updates_group_more_chapters, extraCount, extraCount)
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
                text = item.rowText(now, read = item.update.read),
                selected = item.selected,
                clicks = clicksOf(item),
                downloadIndicator = { DownloadIndicator(item) },
            )
        }
    }
}

@Composable
private fun MangaUpdatesItem.rowText(now: Instant, read: Boolean): UpdateRowText {
    val page = update.lastPageRead.takeIf { !update.read && it > 0L }
        ?.let { stringResource(TLMR.strings.updates_page_badge, it + 1) }
    return UpdateRowText(
        name = update.chapterName,
        details = listOfNotNull(
            fetchTimeText(update.dateFetch, now),
            page,
            update.scanlator?.takeIf { it.isNotBlank() },
        ).joinToString(" · "),
        seen = read,
        progress = null,
        bookmarked = update.bookmark,
        fillermarked = false,
    )
}
