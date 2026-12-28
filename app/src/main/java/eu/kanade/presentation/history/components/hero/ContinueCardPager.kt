package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.continueCardSize
import eu.kanade.presentation.history.components.ArtworkPill
import eu.kanade.presentation.history.continueTitle
import kotlinx.coroutines.launch

/** Big cards with the centered one in the middle and its neighbors peeking; tapping a neighbor centers it. */
@Composable
fun ContinueCardPager(
    entries: List<HistoryEntry>,
    media: HistoryMedia,
    pagerState: PagerState,
    onResume: (HistoryEntry) -> Unit,
    onLongClick: (HistoryEntry) -> Unit,
    maxCardHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val sectionLabel = "${media.continueTitle()}, ${entries.size}"
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                heading()
                contentDescription = sectionLabel
            },
    ) {
        val cardSize = continueCardSize(maxWidth.value, maxCardHeight.value)
        val cardWidth = cardSize.widthDp.dp
        val sidePadding = ((maxWidth - cardWidth) / 2).coerceAtLeast(0.dp)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.nestedScroll(CarouselOverscrollLock),
            contentPadding = PaddingValues(horizontal = sidePadding, vertical = 12.dp),
            pageSize = PageSize.Fixed(cardWidth),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
            // The page count lives above the list and can grow before this item recomposes with the new entries.
            key = { page -> entries.getOrNull(page)?.historyId ?: page },
        ) { page ->
            val entry = entries.getOrNull(page) ?: return@HorizontalPager
            val isCentered = page == pagerState.currentPage
            Box(
                Modifier
                    .height(cardSize.heightDp.dp)
                    .coverFlowEffect(pagerState, page),
            ) {
                ContinueCard(
                    entry = entry,
                    media = media,
                    shape = cardSize.shape,
                    isCentered = isCentered,
                    onClick = {
                        if (isCentered) onResume(entry) else scope.launch { pagerState.animateScrollToPage(page) }
                    },
                    onLongClick = { onLongClick(entry) },
                    modifier = Modifier.fillMaxSize(),
                )
                // The card's description and the section heading already say what the pills do.
                if (entry.sourceName.isNotEmpty()) {
                    ArtworkPill(
                        text = entry.sourceName,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .widthIn(max = cardWidth * 0.6f)
                            .clearAndSetSemantics {},
                    )
                }
                if (isCentered) {
                    ArtworkPill(
                        text = "${page + 1} / ${entries.size}",
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clearAndSetSemantics {},
                    )
                }
            }
        }
    }
}
