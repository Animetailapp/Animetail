package eu.kanade.tachiyomi.util.episode

import eu.kanade.domain.items.episode.model.applyFilters
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.ui.entries.anime.EpisodeList
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

/**
 * Gets next unseen episode with filters and sorting applied
 */
fun List<Episode>.getNextUnseen(
    anime: Anime,
    downloadedOnly: Boolean,
    downloadManager: AnimeDownloadManager,
): Episode? {
    return applyFilters(anime, downloadedOnly, downloadManager).let { episodes ->
        if (anime.sortDescending()) {
            episodes.findLast { !it.seen }
        } else {
            episodes.find { !it.seen }
        }
    }
}

/** The unseen episodes with filters applied, in the order they're watched. */
fun List<Episode>.getUnseenInWatchOrder(
    anime: Anime,
    downloadedOnly: Boolean,
    downloadManager: AnimeDownloadManager,
): List<Episode> {
    val unseen = applyFilters(anime, downloadedOnly, downloadManager).filterNot { it.seen }.toList()
    return if (anime.sortDescending()) unseen.reversed() else unseen
}

/**
 * Gets next unseen episode with filters and sorting applied
 */
fun List<EpisodeList.Item>.getNextUnseen(anime: Anime, downloadedOnly: Boolean): Episode? {
    return applyFilters(anime, downloadedOnly).let { episodes ->
        if (anime.sortDescending()) {
            episodes.findLast { !it.episode.seen }
        } else {
            episodes.find { !it.episode.seen }
        }
    }?.episode
}
