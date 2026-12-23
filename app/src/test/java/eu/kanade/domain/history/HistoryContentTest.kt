package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HistoryContentTest {

    private fun entry(historyId: Long, titleId: Long, inProgress: Boolean) = historyEntry(
        historyId = historyId,
        titleId = titleId,
        number = historyId.toDouble(),
        viewedAt = 1_700_000_000_000L - historyId * 60_000L,
        isSeen = !inProgress,
        progress = if (inProgress) HistoryProgress(position = 1_000, total = 10_000) else null,
    )

    @Test
    fun onlyUnfinishedEntriesAreOfferedToContinue() {
        val entries = listOf(
            entry(1, titleId = 1, inProgress = true),
            entry(2, titleId = 2, inProgress = false),
            entry(3, titleId = 3, inProgress = true),
        )

        assertEquals(listOf(1L, 3L), entries.toContinueEntries().map { it.historyId })
    }

    @Test
    fun anEntryOpenedButNotAdvancedIsOfferedToContinue() {
        val notAdvanced = historyEntry(historyId = 1, progress = HistoryProgress(position = 0, total = 10_000))

        assertEquals(listOf(1L), listOf(notAdvanced).toContinueEntries().map { it.historyId })
    }

    @Test
    fun aTitleWhoseLatestEntryIsFinishedIsNotOffered() {
        val entries = listOf(
            entry(1, titleId = 1, inProgress = false),
            entry(2, titleId = 1, inProgress = true),
        )

        assertTrue(entries.toContinueEntries().isEmpty())
    }

    @Test
    fun eachTitleAppearsOnceWithItsLatestEntry() {
        val entries = listOf(
            entry(1, titleId = 1, inProgress = true),
            entry(2, titleId = 1, inProgress = true),
        )

        assertEquals(listOf(1L), entries.toContinueEntries().map { it.historyId })
    }

    @Test
    fun theCarouselIsCapped() {
        val entries = (1L..15L).map { entry(it, titleId = it, inProgress = true) }

        assertEquals(10, entries.toContinueEntries().size)
        assertEquals(3, entries.toContinueEntries(limit = 3).size)
    }

    @Test
    fun progressFractionNeedsAKnownTotal() {
        assertEquals(0.25f, HistoryProgress(position = 25, total = 100).fraction)
        assertEquals(null, HistoryProgress(position = 14, total = 0).fraction)
        assertEquals(1f, HistoryProgress(position = 200, total = 100).fraction)
    }

    @Test
    fun remainingTimeIsRoundedUpToMinutes() {
        assertEquals(RemainingTime(0, 0), remainingTime(0))
        assertTrue(remainingTime(0).isUnderMinute)
        assertEquals(RemainingTime(0, 1), remainingTime(1))
        assertEquals(RemainingTime(0, 12), remainingTime(11 * 60_000L + 1))
        assertEquals(RemainingTime(0, 23), remainingTime(22 * 60_000L + 30_000))
    }

    @Test
    fun remainingTimeSplitsHoursAndMinutes() {
        assertEquals(RemainingTime(1, 5), remainingTime(65 * 60_000L))
        assertEquals(RemainingTime(1, 0), remainingTime(60 * 60_000L))
        assertEquals(RemainingTime(2, 0), remainingTime(120 * 60_000L))
    }

    @Test
    fun remainingTimeNeedsAKnownTotal() {
        assertEquals(9_000L, HistoryProgress(position = 1_000, total = 10_000).remaining)
        assertEquals(null, HistoryProgress(position = 14, total = 0).remaining)
    }
}
