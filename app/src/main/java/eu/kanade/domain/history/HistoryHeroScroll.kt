package eu.kanade.domain.history

import kotlin.math.abs

private const val BAR_FILL_START = 0.7f

/**
 * How much of the "continue" hero, the first list item, has scrolled out of view: 0 while it is untouched, 1 once
 * it is gone.
 */
fun heroScrollProgress(firstVisibleIndex: Int, firstVisibleOffset: Int, heroHeight: Int): Float = when {
    firstVisibleIndex > 0 -> 1f
    heroHeight <= 0 -> 0f
    else -> (firstVisibleOffset.toFloat() / heroHeight).coerceIn(0f, 1f)
}

/**
 * Background opacity of the top bar for a hero [progress]: see-through while the cards are under it, filling in over
 * the last stretch so it is opaque right when the tabs below the hero reach the bar and pin there.
 */
fun heroBarOpacity(progress: Float): Float =
    ((progress - BAR_FILL_START) / (1f - BAR_FILL_START)).coerceIn(0f, 1f)

/**
 * How far below their pinned place, right under the toolbar, the tabs sit: they follow the bottom of a hero
 * [heroHeight] tall with [scrolled] pixels of it gone, and stay pinned once it is all gone.
 */
fun heroTabsDrop(heroHeight: Int, scrolled: Int): Float = (heroHeight - scrolled).coerceAtLeast(0).toFloat()

/**
 * A chrome value (bar opacity, tabs position) while the pager moves from [page] towards its neighbor: [pageValue]
 * reads a page's own value and the two are blended by how far the swipe went, so the chrome doesn't jump when only
 * one page shows a hero.
 */
fun pagerBlend(
    page: Int,
    offsetFraction: Float,
    pageCount: Int,
    pageValue: (page: Int) -> Float,
): Float {
    val current = pageValue(page)
    val neighbor = (if (offsetFraction < 0f) page - 1 else page + 1).coerceIn(0, pageCount - 1)
    if (neighbor == page) return current
    val share = abs(offsetFraction).coerceIn(0f, 1f)
    return current + (pageValue(neighbor) - current) * share
}

/** How far [page] sits from the pager's current position, in pages: 0 when settled on it, ±1 for a neighbor. */
fun pageDistance(page: Int, currentPage: Int, offsetFraction: Float): Float = currentPage + offsetFraction - page

/** Opacity of a page's hero art while the pager moves, so switching tabs crossfades the art instead of sliding it. */
fun pageArtAlpha(distance: Float): Float = (1f - abs(distance)).coerceIn(0f, 1f)
