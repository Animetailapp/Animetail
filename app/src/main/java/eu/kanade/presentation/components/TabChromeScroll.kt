package eu.kanade.presentation.components

/** Below this height (a phone in landscape) the tabs make way too, not only the toolbar. */
private const val COMPACT_HEIGHT_DP = 480

/** Under this background opacity the chrome still sits over a page's art and needs light content. */
private const val OVER_ART_OPACITY = 0.5f

/** Which part of the overlaid chrome scrolls away with the content. */
enum class TabChromeCollapse {
    /** The toolbar row hides and the tabs stay pinned under the status bar. */
    Toolbar,

    /** Toolbar and tabs both hide, leaving only the status bar. */
    All,
}

fun tabChromeCollapse(screenHeightDp: Int): TabChromeCollapse =
    if (screenHeightDp < COMPACT_HEIGHT_DP) TabChromeCollapse.All else TabChromeCollapse.Toolbar

/** How far the chrome can move up: the toolbar row without the status bar it reaches under, plus the tabs if they hide. */
fun collapsibleChromeHeight(
    collapse: TabChromeCollapse,
    toolbarHeight: Float,
    tabsHeight: Float,
    statusBarHeight: Float,
): Float {
    val toolbarRow = (toolbarHeight - statusBarHeight).coerceAtLeast(0f)
    return when (collapse) {
        TabChromeCollapse.Toolbar -> toolbarRow
        TabChromeCollapse.All -> toolbarRow + tabsHeight
    }
}

/** New collapse offset after a vertical scroll of [delta] (negative while scrolling down the content). */
fun collapsedChromeOffset(
    current: Float,
    delta: Float,
    max: Float,
): Float = (current - delta).coerceIn(0f, max.coerceAtLeast(0f))

/** Where a half-hidden chrome settles once the scroll stops, so it never stays cut in half. */
fun settledChromeOffset(current: Float, max: Float): Float = if (current < max / 2) 0f else max

/** Opacity of the toolbar row while it slides away: gone before it reaches the status bar. */
fun toolbarRowAlpha(offset: Float, toolbarRow: Float): Float =
    if (toolbarRow <= 0f) 1f else (1f - offset / toolbarRow).coerceIn(0f, 1f)

fun isChromeOverArt(backgroundOpacity: Float): Boolean = backgroundOpacity < OVER_ART_OPACITY
