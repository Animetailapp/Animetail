package eu.kanade.presentation.updates.manga

import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.manga.components.ChapterDownloadAction
import eu.kanade.presentation.entries.manga.components.ChapterDownloadIndicator
import eu.kanade.presentation.updates.components.UpdateFeatureCard
import eu.kanade.presentation.updates.components.UpdateFeatureSize
import eu.kanade.presentation.updates.components.UpdateGridCard
import eu.kanade.presentation.updates.components.fetchTimeText
import eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesItem
import mihon.domain.calendar.DateGroupEntry
import mihon.domain.calendar.UpdateCardSlot
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Instant

/** The key that identifies one update in the grid. */
internal fun mangaUpdateKey(item: MangaUpdatesItem) = "${item.update.mangaId}-${item.update.chapterId}"

/**
 * Draws the updates of one manga on one day: the newest entry of the list as the hero card, the others as
 * grid cards. A group of several chapters shows the newest one and counts the rest.
 */
@Composable
internal fun LazyGridItemScope.MangaUpdatesUiItem(
    group: DateGroupEntry.Item<MangaUpdatesItem>,
    now: Instant,
    slot: UpdateCardSlot,
    selectionMode: Boolean,
    onUpdateSelected: (MangaUpdatesItem, Boolean, Boolean) -> Unit,
    onGroupSelected: (List<MangaUpdatesItem>, Boolean) -> Unit,
    onClickCover: (MangaUpdatesItem) -> Unit,
    onClickUpdate: (MangaUpdatesItem) -> Unit,
    onDownloadChapter: (List<MangaUpdatesItem>, ChapterDownloadAction) -> Unit,
) {
    val updatesItem = group.newest
    val update = updatesItem.update
    val selected = group.items.all { it.selected }
    val read = group.items.all { it.update.read }
    val onClick = when {
        group.isGroup && selectionMode -> {
            { onGroupSelected(group.items, !selected) }
        }

        group.isGroup -> {
            { onClickCover(updatesItem) }
        }

        selectionMode -> {
            { onUpdateSelected(updatesItem, !updatesItem.selected, false) }
        }

        else -> {
            { onClickUpdate(updatesItem) }
        }
    }
    val onLongClick = if (group.isGroup) {
        { onGroupSelected(group.items, !selected) }
    } else {
        { onUpdateSelected(updatesItem, !updatesItem.selected, true) }
    }
    val onClickTitle = { onClickCover(updatesItem) }.takeIf { !selectionMode }
    val downloadIndicator: (@Composable () -> Unit)? = if (group.isGroup) {
        null
    } else {
        {
            ChapterDownloadIndicator(
                enabled = !selectionMode,
                downloadStateProvider = updatesItem.downloadStateProvider,
                downloadProgressProvider = updatesItem.downloadProgressProvider,
                onClick = { onDownloadChapter(listOf(updatesItem), it) },
            )
        }
    }
    val extraCount = group.items.size - 1
    val extraCountText = if (group.isGroup) {
        pluralStringResource(TLMR.plurals.updates_group_more_chapters, extraCount, extraCount)
    } else {
        ""
    }
    val progressText = update.lastPageRead.takeIf { !group.isGroup && !read && it > 0L }
        ?.let { stringResource(TLMR.strings.updates_page_badge, it + 1) }
    val subtitle = listOfNotNull(update.chapterName, update.scanlator?.takeIf { it.isNotBlank() })
        .joinToString(" · ")
    val fetchTime = fetchTimeText(update.dateFetch, now)
    val readText = stringResource(TLMR.strings.updates_read_badge)

    val featureSize = when (slot) {
        UpdateCardSlot.HERO, UpdateCardSlot.LONE_HERO -> UpdateFeatureSize.HERO
        UpdateCardSlot.WIDE -> UpdateFeatureSize.WIDE
        UpdateCardSlot.TILE -> null
    }

    if (featureSize != null) {
        UpdateFeatureCard(
            size = featureSize,
            cover = update.coverData,
            title = update.mangaTitle,
            subtitle = subtitle,
            progressText = progressText,
            fetchTime = fetchTime,
            seen = read,
            seenText = readText,
            selected = selected,
            progress = null,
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
            title = update.mangaTitle,
            subtitle = subtitle,
            progressText = progressText,
            fetchTime = fetchTime,
            seen = read,
            seenText = readText,
            selected = selected,
            progress = null,
            bookmarked = update.bookmark,
            fillermarked = false,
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
