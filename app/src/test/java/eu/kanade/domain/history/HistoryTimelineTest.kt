package eu.kanade.domain.history

import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HistoryTimelineTest {

    private val dayMillis = 24 * 60 * 60 * 1000L

    private fun entry(historyId: Long, titleId: Long, day: Int = 0, minute: Int = 0) = historyEntry(
        historyId = historyId,
        titleId = titleId,
        viewedAt = day * dayMillis + dayMillis / 2 - minute * 60_000L,
    )

    private fun List<HistoryEntry>.days() = toHistoryDays { LocalDate.fromEpochDays((it / dayMillis).toInt()) }

    @Test
    fun episodesOfOneTitleWithinADayShareARow() {
        val row = listOf(
            entry(1, titleId = 1, day = 3),
            entry(2, titleId = 1, day = 3, minute = 30),
            entry(3, titleId = 1, day = 3, minute = 60),
        ).days().single().rows.single()

        assertEquals(1L, row.latest.historyId)
        assertEquals(listOf(1L, 2L, 3L), row.entryIds)
    }

    @Test
    fun interleavedTitlesAreGroupedAndOrderedByTheirLatestEntry() {
        val rows = listOf(
            entry(1, titleId = 1, day = 3),
            entry(2, titleId = 2, day = 3, minute = 10),
            entry(3, titleId = 1, day = 3, minute = 20),
        ).days().single().rows

        assertEquals(listOf(1L, 2L), rows.map { it.latest.titleId })
        assertEquals(listOf(1L, 3L), rows.first().entryIds)
    }

    @Test
    fun theSameTitleOnDifferentDaysGetsARowPerDay() {
        val days = listOf(
            entry(1, titleId = 1, day = 4),
            entry(2, titleId = 1, day = 3),
        ).days()

        assertEquals(2, days.size)
        assertTrue(days.all { it.rows.single().entries.size == 1 })
        assertTrue(days[0].date > days[1].date)
    }

    @Test
    fun emptyHistoryHasNoDays() {
        assertTrue(emptyList<HistoryEntry>().days().isEmpty())
    }
}
