package aniyomi.core.common.torrent

import aniyomi.core.common.torrent.model.FileStats
import java.io.File

/**
 * Picks the file of a torrent to play.
 *
 * A link's `index` means different things depending on who built it: TorrServer file ids (1-based,
 * sorted by path) for links made from the server's own file list, but the position in the torrent's
 * original file order (0-based, Stremio's `fileIdx`) for Torrentio and Stremio. Both extensions put
 * the file name in the video title, so a file named there wins over the index.
 */
object TorrentFileSelector {

    /**
     * @param files the torrent's files as TorrServer lists them.
     * @param index the `index` the link carried, if any.
     * @param videoTitle the title the extension gave the video.
     * @return the TorrServer id of the file to play, or null when the torrent lists no files.
     */
    fun select(files: List<FileStats>, index: Int?, videoTitle: String): Int? {
        val identified = files.filter { it.id != null }
        if (identified.isEmpty()) return null
        return namedInTitle(identified, videoTitle)?.id
            ?: identified.firstOrNull { it.id == index }?.id
            ?: identified.maxBy { it.length }.id
    }

    private fun namedInTitle(files: List<FileStats>, videoTitle: String): FileStats? {
        val titleLines = videoTitle.lines().map { it.trim() }
        return files
            .filter { File(it.path).name in titleLines }
            // Two files with the same name in different folders can't be told apart by the title.
            .singleOrNull()
    }
}
