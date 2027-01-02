package eu.kanade.domain.history

/** Where an episode row sits in the stack of segments inside a title card. */
enum class SegmentPosition { Single, First, Middle, Last }

fun segmentPosition(index: Int, count: Int): SegmentPosition = when {
    count <= 1 -> SegmentPosition.Single
    index == 0 -> SegmentPosition.First
    index == count - 1 -> SegmentPosition.Last
    else -> SegmentPosition.Middle
}

/** What the card header says about a title's day: how many items were opened and when the last one was. */
data class HistoryCardSummary(val itemCount: Int, val lastViewedAt: Long)

fun HistoryRow.summary() = HistoryCardSummary(
    itemCount = entries.size,
    lastViewedAt = entries.maxOf { it.viewedAt },
)
