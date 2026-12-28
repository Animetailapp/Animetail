package eu.kanade.presentation.history

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryContent
import eu.kanade.domain.history.HistoryLayout
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryRow
import eu.kanade.domain.history.bannerArt
import eu.kanade.domain.history.segmentPosition
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.LocalOverlayTabsHeight
import eu.kanade.presentation.components.OverlayTabsBottomSpace
import eu.kanade.presentation.history.components.HistoryRowSheet
import eu.kanade.presentation.history.components.card.HistoryTitleCard
import eu.kanade.presentation.history.components.card.segmentShape
import eu.kanade.presentation.history.components.compact.HistoryCompactTitle
import eu.kanade.presentation.history.components.hero.HeroTabsGap
import eu.kanade.presentation.history.components.hero.HistoryHero
import eu.kanade.presentation.history.components.hero.ShareHero
import eu.kanade.presentation.history.components.hero.ShareScrollToTop
import eu.kanade.presentation.history.components.hero.centeredEntry
import eu.kanade.presentation.history.components.hero.heroContentFade
import eu.kanade.presentation.history.components.hero.rememberHeroScrollState
import eu.kanade.presentation.history.components.timeline.HistoryDayHeader
import eu.kanade.presentation.history.components.timeline.TimelineInsets
import eu.kanade.presentation.history.components.timeline.stickBelowTabs
import eu.kanade.presentation.history.components.timeline.timelineRail
import eu.kanade.presentation.util.rememberIs24HourSystem
import mihon.app.di.appGraph
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.util.collectAsState

private val MaxContentWidth = 720.dp
private val MinWidthForRail = 360.dp

// The card carousel's vertical padding, top and bottom.
private val HeroCardMargins = 24.dp

@Composable
fun HistoryList(
    content: HistoryContent,
    media: HistoryMedia,
    layout: HistoryLayout,
    showContinue: Boolean,
    actions: HistoryActions,
    selection: HistorySelectionState,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current
    val layoutDirection = LocalLayoutDirection.current
    val is24HourSystem = rememberIs24HourSystem()
    val timeFormat by remember { context.appGraph.uiPreferences.timeFormat }.collectAsState()
    val timeFormatter = remember(timeFormat, locale, is24HourSystem) {
        UiPreferences.timeFormat(timeFormat, locale.platformLocale, is24HourSystem)
    }

    var sheetRow by remember { mutableStateOf<HistoryRow?>(null) }
    val heroEntries = content.continueEntries.takeIf {
        layout == HistoryLayout.Detailed && showContinue && it.isNotEmpty()
    }
    val listState = rememberLazyListState()
    val heroScroll = rememberHeroScrollState(listState)
    val heroPager = rememberPagerState(pageCount = { heroEntries?.size ?: 0 })
    if (heroEntries != null) ShareHero(media, heroScroll) { centeredEntry(heroEntries, heroPager).bannerArt }
    ShareScrollToTop(media, listState)

    // The top padding is the tabbed chrome drawn over this page, with the hero art behind both; the list starts below.
    // With a hero the tabs ride its bottom instead: the list starts right under the toolbar and keeps the tabs' height
    // as top padding, so sticky day headers stop below the pinned tabs.
    val chromeHeight = contentPadding.calculateTopPadding()
    val tabsHeight = LocalOverlayTabsHeight.current
    val tabsHeightPx = with(LocalDensity.current) { tabsHeight.roundToPx() }
    // The two heights can be a frame apart when the window changes, and a negative padding crashes.
    val toolbarHeight = (chromeHeight - tabsHeight).coerceAtLeast(0.dp)
    val gapPx = with(LocalDensity.current) { OverlayTabsBottomSpace.roundToPx() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Centers the list on wide screens. It's padding, not a narrower list, so the carousel can reach the edges.
        val sideSpace = ((maxWidth - MaxContentWidth) / 2).coerceAtLeast(0.dp)
        val listPadding = PaddingValues(
            start = sideSpace + contentPadding.calculateStartPadding(layoutDirection),
            end = sideSpace + contentPadding.calculateEndPadding(layoutDirection),
            top = if (heroEntries != null) tabsHeight else 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        )
        val insets = TimelineInsets(showRail = maxWidth >= MinWidthForRail)
        val maxCardHeight = maxHeight - chromeHeight - contentPadding.calculateBottomPadding() -
            HeroCardMargins - HeroTabsGap
        val railColor = MaterialTheme.colorScheme.outlineVariant
        FastScrollLazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (heroEntries != null) toolbarHeight else chromeHeight),
            state = listState,
            contentPadding = listPadding,
        ) {
            heroEntries?.let { entries ->
                item(key = "continue", contentType = "continue") {
                    HistoryHero(
                        entries = entries,
                        media = media,
                        pagerState = heroPager,
                        onResume = actions.onClickResume,
                        onLongClick = { sheetRow = HistoryRow(listOf(it)) },
                        maxCardHeight = maxCardHeight,
                        tabsSpace = tabsHeight,
                        sideSpace = sideSpace,
                        modifier = Modifier
                            // The hero is pulled up by the tabs' height, so it scrolls that much less before the tabs pin.
                            .onSizeChanged { heroScroll.heroHeight = it.height - tabsHeightPx }
                            .heroContentFade(heroScroll),
                    )
                }
            }

            content.days.forEachIndexed { index, day ->
                stickyHeader(key = "day-${day.date}", contentType = "header") {
                    HistoryDayHeader(
                        date = day.date,
                        titleCount = day.rows.size,
                        insets = insets,
                        isFirstDay = index == 0,
                        singleLine = layout == HistoryLayout.Compact,
                        modifier = Modifier.stickBelowTabs(
                            listState = listState,
                            key = "day-${day.date}",
                            insetPx = if (heroEntries != null) tabsHeightPx else 0,
                            gapPx = gapPx,
                            gapColor = MaterialTheme.colorScheme.surface,
                            isHeaderKey = { (it as? String)?.startsWith("day-") == true },
                        ),
                    )
                }
                if (layout == HistoryLayout.Compact) {
                    itemsIndexed(
                        items = day.rows,
                        key = { _, row -> "row-${day.date}-${row.latest.titleId}" },
                        contentType = { _, _ -> "compactRow" },
                    ) { rowIndex, row ->
                        HistoryCompactTitle(
                            modifier = Modifier
                                .animateItem()
                                .timelineRail(insets, railColor)
                                .padding(insets.horizontal)
                                .padding(top = 1.dp, bottom = if (rowIndex == day.rows.lastIndex) 12.dp else 1.dp),
                            row = row,
                            media = media,
                            shape = segmentShape(segmentPosition(rowIndex, day.rows.size)),
                            timeFormatter = timeFormatter,
                            actions = actions,
                            selection = selection,
                            onOpenMenu = { sheetRow = row },
                        )
                    }
                    return@forEachIndexed
                }
                items(
                    items = day.rows,
                    key = { "row-${day.date}-${it.latest.titleId}" },
                    contentType = { "row" },
                ) { row ->
                    HistoryTitleCard(
                        modifier = Modifier
                            .animateItem()
                            .timelineRail(insets, railColor)
                            .padding(insets.horizontal)
                            .padding(vertical = 6.dp),
                        row = row,
                        media = media,
                        timeFormatter = timeFormatter,
                        actions = actions,
                        selection = selection,
                        onOpenTitleMenu = { sheetRow = row },
                        onOpenEntryMenu = { sheetRow = HistoryRow(listOf(it)) },
                    )
                }
            }
        }
    }

    sheetRow?.let { row ->
        HistoryRowSheet(
            row = row,
            media = media,
            timeFormatter = timeFormatter,
            actions = actions,
            onSelect = { selection.toggle(row.entryIds) },
            onDismissRequest = { sheetRow = null },
        )
    }
}
