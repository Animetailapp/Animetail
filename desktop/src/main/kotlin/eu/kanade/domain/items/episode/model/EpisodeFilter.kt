package eu.kanade.domain.items.episode.model

import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

fun List<Episode>.applyFilters(
    anime: Anime,
    downloadedOnly: Boolean,
    downloadManager: AnimeDownloadManager? = null,
    sourceName: String = anime.source.toString(),
): List<Episode> {
    val unseenFilter = anime.unseenFilter
    val bookmarkFilter = anime.bookmarkedFilter
    return filter { ep ->
        if (unseenFilter == TriState.ENABLED_IS && ep.seen) return@filter false
        if (unseenFilter == TriState.ENABLED_NOT && !ep.seen) return@filter false
        if (bookmarkFilter == TriState.ENABLED_IS && !ep.bookmark) return@filter false
        if (bookmarkFilter == TriState.ENABLED_NOT && ep.bookmark) return@filter false
        if (downloadedOnly && downloadManager != null) {
            if (!downloadManager.isEpisodeDownloaded(sourceName, anime.title, ep.name)) return@filter false
        }
        true
    }
}
