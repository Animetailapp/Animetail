package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia

/** Space the hero adds under the pager's own bottom padding (where the card shadow falls) before the tabs. */
val HeroTabsGap = 8.dp

/**
 * Big cover cards of the "continue" section, with [tabsSpace] left below them for the tabs that ride the bottom of
 * the hero. The cards also take the [sideSpace] the list leaves empty on each side. The list draws the centered
 * title's art behind them.
 */
@Composable
fun HistoryHero(
    entries: List<HistoryEntry>,
    media: HistoryMedia,
    pagerState: PagerState,
    onResume: (HistoryEntry) -> Unit,
    onLongClick: (HistoryEntry) -> Unit,
    maxCardHeight: Dp,
    tabsSpace: Dp,
    sideSpace: Dp,
    modifier: Modifier = Modifier,
) {
    ContinueCardPager(
        entries = entries,
        media = media,
        pagerState = pagerState,
        onResume = onResume,
        onLongClick = onLongClick,
        maxCardHeight = maxCardHeight,
        modifier = Modifier
            .pullUp(tabsSpace)
            .extendSideways(sideSpace)
            .then(modifier)
            .padding(bottom = tabsSpace + HeroTabsGap),
    )
}

/**
 * Reports [amount] less height and draws the content that much higher. The list keeps [amount] of top padding so its
 * sticky headers stop under the pinned tabs, and this lets the hero start at the top of the list regardless.
 */
private fun Modifier.pullUp(amount: Dp): Modifier = layout { measurable, constraints ->
    val shift = amount.roundToPx()
    val placeable = measurable.measure(constraints)
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}

/** Draws the content [amount] wider on each side than the width it reports. */
private fun Modifier.extendSideways(amount: Dp): Modifier = layout { measurable, constraints ->
    val extra = amount.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = extra * 2))
    layout((placeable.width - extra * 2).coerceAtLeast(0), placeable.height) { placeable.place(-extra, 0) }
}

fun centeredEntry(entries: List<HistoryEntry>, pagerState: PagerState): HistoryEntry =
    entries[pagerState.currentPage.coerceIn(0, entries.lastIndex)]
