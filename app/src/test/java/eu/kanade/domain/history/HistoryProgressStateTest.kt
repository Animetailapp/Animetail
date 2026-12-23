package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HistoryProgressStateTest {

    private fun entry(progress: HistoryProgress?, isSeen: Boolean = false) =
        historyEntry(progress = progress, isSeen = isSeen)

    @Test
    fun `a seen entry is finished`() {
        assertEquals(HistoryProgressState.Finished, entry(null, isSeen = true).progressState(HistoryMedia.Anime))
        assertEquals(HistoryProgressState.Finished, entry(null, isSeen = true).progressState(HistoryMedia.Manga))
    }

    @Test
    fun `an unseen entry without progress is not finished`() {
        assertEquals(HistoryProgressState.Unknown, entry(null).progressState(HistoryMedia.Anime))
    }

    @Test
    fun `an anime opened but not advanced has nothing to draw`() {
        val state = entry(HistoryProgress(position = 0, total = 1_500_000)).progressState(HistoryMedia.Anime)

        assertEquals(HistoryProgressState.Unknown, state)
    }

    @Test
    fun `a manga chapter opened but not advanced is on page one`() {
        val state = entry(HistoryProgress(position = 0, total = 0)).progressState(HistoryMedia.Manga)

        assertEquals(HistoryProgressState.Page(page = 1, fraction = null), state)
    }

    @Test
    fun `anime with a known length reports the time left`() {
        val state = entry(HistoryProgress(position = 600_000, total = 1_500_000)).progressState(HistoryMedia.Anime)

        assertEquals(HistoryProgressState.TimeLeft(fraction = 0.4f, remainingMillis = 900_000), state)
    }

    @Test
    fun `anime without a length has nothing to draw`() {
        val state = entry(HistoryProgress(position = 600_000, total = 0)).progressState(HistoryMedia.Anime)

        assertEquals(HistoryProgressState.Unknown, state)
    }

    @Test
    fun `manga reports the page counted from one`() {
        val state = entry(HistoryProgress(position = 13, total = 0)).progressState(HistoryMedia.Manga)

        assertEquals(HistoryProgressState.Page(page = 14, fraction = null), state)
    }

    @Test
    fun `manga with a page count also reports the fraction`() {
        val state = entry(HistoryProgress(position = 5, total = 20)).progressState(HistoryMedia.Manga)

        assertEquals(HistoryProgressState.Page(page = 6, fraction = 0.25f), state)
    }
}
