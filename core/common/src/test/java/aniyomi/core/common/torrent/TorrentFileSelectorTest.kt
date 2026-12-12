package aniyomi.core.common.torrent

import aniyomi.core.common.torrent.model.FileStats
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TorrentFileSelectorTest {

    // TorrServer sorts by path: the pack lists E02 first, so Torrentio's fileIdx for E02 is 0.
    private val seasonPack = listOf(
        FileStats(id = 1, path = "Reacher S01/Reacher S01E01.mkv", length = 2_574_568_772),
        FileStats(id = 2, path = "Reacher S01/Reacher S01E02.mkv", length = 2_731_119_897),
        FileStats(id = 3, path = "Reacher S01/Reacher S01E03.mkv", length = 2_223_075_800),
    )

    @Test
    fun `file named in the title wins over the index`() {
        val title = "1080p\nReacher S01\nReacher S01E02.mkv\n👤 104 💾 2.5 GB"

        assertEquals(2, TorrentFileSelector.select(seasonPack, index = 0, videoTitle = title))
    }

    @Test
    fun `index is a TorrServer id when the title names no file`() {
        assertEquals(3, TorrentFileSelector.select(seasonPack, index = 3, videoTitle = "1080p"))
    }

    @Test
    fun `largest file when the index matches no file`() {
        val episodeWithExtras = listOf(
            FileStats(id = 1, path = "Ep/Episode.mkv", length = 1_500_000_000),
            FileStats(id = 2, path = "Ep/Episode.nfo", length = 4_000),
            FileStats(id = 3, path = "Ep/Downloaded from site.txt", length = 100),
        )

        assertEquals(1, TorrentFileSelector.select(episodeWithExtras, index = 0, videoTitle = "4k"))
    }

    @Test
    fun `same file name in two folders falls back to the index`() {
        val files = listOf(
            FileStats(id = 1, path = "Disc 1/Movie.mkv", length = 10),
            FileStats(id = 2, path = "Disc 2/Movie.mkv", length = 20),
        )

        assertEquals(1, TorrentFileSelector.select(files, index = 1, videoTitle = "Movie.mkv"))
    }

    @Test
    fun `no files gives no choice`() {
        assertNull(TorrentFileSelector.select(emptyList(), index = 2, videoTitle = "x"))
    }
}
