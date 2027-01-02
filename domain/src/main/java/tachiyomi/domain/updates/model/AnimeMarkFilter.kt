package tachiyomi.domain.updates.model

import tachiyomi.core.common.preference.TriState

/**
 * Whether an anime update passes the bookmark and filler mark filters of the "more filters" dialog.
 * [TriState.ENABLED_IS] keeps only marked updates and [TriState.ENABLED_NOT] only unmarked ones.
 */
fun matchesMarkFilters(
    bookmarked: Boolean,
    fillermarked: Boolean,
    bookmarkFilter: TriState,
    fillermarkFilter: TriState,
): Boolean = bookmarkFilter.accepts(bookmarked) && fillermarkFilter.accepts(fillermarked)

private fun TriState.accepts(marked: Boolean): Boolean = when (this) {
    TriState.DISABLED -> true
    TriState.ENABLED_IS -> marked
    TriState.ENABLED_NOT -> !marked
}

/** The value a query binds for this filter: null leaves the column unfiltered. */
fun TriState.toBooleanOrNull(): Boolean? = when (this) {
    TriState.DISABLED -> null
    TriState.ENABLED_IS -> true
    TriState.ENABLED_NOT -> false
}
