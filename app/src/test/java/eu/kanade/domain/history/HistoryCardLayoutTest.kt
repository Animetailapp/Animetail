package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HistoryCardLayoutTest {

    @Test
    fun `a lone row is a single segment`() {
        assertEquals(SegmentPosition.Single, segmentPosition(index = 0, count = 1))
    }

    @Test
    fun `rows are first, middle and last`() {
        val positions = (0..3).map { segmentPosition(it, count = 4) }

        assertEquals(
            listOf(SegmentPosition.First, SegmentPosition.Middle, SegmentPosition.Middle, SegmentPosition.Last),
            positions,
        )
    }

    @Test
    fun `two rows have no middle`() {
        assertEquals(SegmentPosition.First, segmentPosition(0, count = 2))
        assertEquals(SegmentPosition.Last, segmentPosition(1, count = 2))
    }

    @Test
    fun `summary counts every entry and keeps the latest time`() {
        val row = HistoryRow(
            listOf(
                historyEntry(historyId = 1, viewedAt = 100),
                historyEntry(historyId = 2, viewedAt = 300),
                historyEntry(historyId = 3, viewedAt = 200),
            ),
        )

        assertEquals(HistoryCardSummary(itemCount = 3, lastViewedAt = 300), row.summary())
    }
}
