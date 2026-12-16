package eu.kanade.tachiyomi.ui.download.library.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DownloadPlaybackTest {

    private data class Episode(val id: Long, val sourceOrder: Long)

    @Test
    fun `items play from the oldest, the last one the source lists`() {
        val newest = Episode(id = 3, sourceOrder = 0)
        val middle = Episode(id = 2, sourceOrder = 1)
        val oldest = Episode(id = 1, sourceOrder = 2)

        assertEquals(listOf(oldest, middle, newest), listOf(newest, oldest, middle).inPlaybackOrder { it.sourceOrder })
    }

    @Test
    fun `a selection plays in episode order, not in the order it was picked`() {
        val playbackOrder = listOf(1L, 2L, 5L, 9L, 12L)

        assertEquals(listOf(2L, 5L, 9L), selectionInPlaybackOrder(playbackOrder, linkedSetOf(5L, 2L, 9L)))
    }

    @Test
    fun `selected ids that are no longer downloaded are left out`() {
        assertEquals(listOf(1L), selectionInPlaybackOrder(listOf(1L, 2L), setOf(1L, 7L)))
    }

    @Test
    fun `a tapped episode goes to the cast device only with tap to cast on`() {
        assertEquals(
            DownloadOpenTarget.Cast,
            downloadOpenTarget(true, externalPlayer = null, castsTappedEpisodes = true),
        )
        assertEquals(
            DownloadOpenTarget.Player,
            downloadOpenTarget(true, externalPlayer = null, castsTappedEpisodes = false),
        )
    }

    @Test
    fun `a player picked from the menu plays on the phone even with tap to cast on`() {
        assertEquals(
            DownloadOpenTarget.Player,
            downloadOpenTarget(true, externalPlayer = true, castsTappedEpisodes = true),
        )
        assertEquals(
            DownloadOpenTarget.Player,
            downloadOpenTarget(true, externalPlayer = false, castsTappedEpisodes = true),
        )
    }

    @Test
    fun `chapters always open in the reader`() {
        assertEquals(
            DownloadOpenTarget.Reader,
            downloadOpenTarget(false, externalPlayer = null, castsTappedEpisodes = true),
        )
    }

    @Test
    fun `the titles grid fits cards of the minimum width and keeps two columns on narrow screens`() {
        val minCell = 200
        val spacing = 0

        assertEquals(2, downloadedTitleColumns(360, minCell, spacing))
        assertEquals(2, downloadedTitleColumns(411, minCell, spacing))
        assertEquals(4, downloadedTitleColumns(915, minCell, spacing))
        assertEquals(6, downloadedTitleColumns(1280, minCell, spacing))
    }

    @Test
    fun `spacing between cards counts towards the width they need`() {
        assertEquals(3, downloadedTitleColumns(640, 200, 10))
        assertEquals(2, downloadedTitleColumns(619, 200, 10))
    }
}
