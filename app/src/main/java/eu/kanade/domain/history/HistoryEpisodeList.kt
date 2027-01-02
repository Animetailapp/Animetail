package eu.kanade.domain.history

const val COLLAPSED_EPISODE_COUNT = 3

/** Episode rows a title card draws and how many stay behind "Show more". */
data class VisibleEpisodes(val shown: List<HistoryEntry>, val hiddenCount: Int) {
    /** Whether the card needs the show more / show less toggle. */
    val isToggleable: Boolean get() = hiddenCount > 0 || shown.size > COLLAPSED_EPISODE_COUNT
}

/**
 * The row's entries newest first, so the time column reads like a log; collapsed rows keep only the
 * [COLLAPSED_EPISODE_COUNT] most recent.
 */
fun HistoryRow.visibleEpisodes(expanded: Boolean): VisibleEpisodes {
    val newestFirst = entries.sortedByDescending { it.viewedAt }
    if (expanded || newestFirst.size <= COLLAPSED_EPISODE_COUNT) return VisibleEpisodes(newestFirst, 0)
    return VisibleEpisodes(
        shown = newestFirst.take(COLLAPSED_EPISODE_COUNT),
        hiddenCount = newestFirst.size - COLLAPSED_EPISODE_COUNT,
    )
}
