package eu.kanade.tachiyomi.ui.reader.viewer.pager

import eu.kanade.tachiyomi.ui.reader.viewer.computeDoublePagePair

class PagerPageTracker(
    var currentPage: Int = 0,
    var totalPages: Int = 0,
    var shiftDoublePage: Boolean = false,
) {
    fun currentPair(): Pair<Int, Int?> = computeDoublePagePair(currentPage, totalPages, shiftDoublePage)

    fun step(delta: Int, isDoublePage: Boolean): Int {
        if (totalPages <= 0) return 0
        val next = if (isDoublePage) {
            when {
                delta > 0 && shiftDoublePage && currentPage == 0 -> 1
                delta > 0 -> currentPage + 2
                delta < 0 && shiftDoublePage && currentPage == 1 -> 0
                delta < 0 -> currentPage - 2
                else -> currentPage
            }
        } else {
            currentPage + delta
        }.coerceIn(0, totalPages - 1)
        currentPage = next
        return next
    }
}
