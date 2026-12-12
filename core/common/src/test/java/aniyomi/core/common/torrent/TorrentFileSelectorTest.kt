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

        assertEquals(2, TorrentFileSelector.select(seasonPack, TorrentFileIndex.OriginalOrder(0), videoTitle = title))
    }

    @Test
    fun `server id is used when the title names no file`() {
        val index = TorrentFileIndex.ServerId(3)

        assertEquals(3, TorrentFileSelector.select(seasonPack, index, videoTitle = "1080p"))
    }

    @Test
    fun `original order is not mistaken for a server id when the title names no file`() {
        // Position 1 in the original order would be E02 here, but id 1 is E01.
        val index = TorrentFileIndex.OriginalOrder(1)

        assertEquals(2, TorrentFileSelector.select(seasonPack, index, videoTitle = "1080p"))
    }

    @Test
    fun `server id matching no file falls back to the largest`() {
        val episodeWithExtras = listOf(
            FileStats(id = 1, path = "Ep/Episode.mkv", length = 1_500_000_000),
            FileStats(id = 2, path = "Ep/Episode.nfo", length = 4_000),
            FileStats(id = 3, path = "Ep/Downloaded from site.txt", length = 100),
        )

        assertEquals(1, TorrentFileSelector.select(episodeWithExtras, TorrentFileIndex.ServerId(9), videoTitle = "4k"))
    }

    @Test
    fun `same file name in two folders falls back to the server id`() {
        val files = listOf(
            FileStats(id = 1, path = "Disc 1/Movie.mkv", length = 10),
            FileStats(id = 2, path = "Disc 2/Movie.mkv", length = 20),
        )

        assertEquals(1, TorrentFileSelector.select(files, TorrentFileIndex.ServerId(1), videoTitle = "Movie.mkv"))
    }

    @Test
    fun `same file name in two folders ignores original order`() {
        val files = listOf(
            FileStats(id = 1, path = "Disc 1/Movie.mkv", length = 10),
            FileStats(id = 2, path = "Disc 2/Movie.mkv", length = 20),
        )

        assertEquals(2, TorrentFileSelector.select(files, TorrentFileIndex.OriginalOrder(0), videoTitle = "Movie.mkv"))
    }

    @Test
    fun `missing index and title picks the largest`() {
        assertEquals(2, TorrentFileSelector.select(seasonPack, index = null, videoTitle = ""))
    }

    @Test
    fun `no files gives no choice`() {
        assertNull(TorrentFileSelector.select(emptyList(), TorrentFileIndex.ServerId(2), videoTitle = "x"))
    }
}
