package eu.kanade.tachiyomi.util.episode

import com.animetail.desktop.data.EpisodeItem

fun List<EpisodeItem>.filterDownloadedEpisodes(
    downloadedIds: Set<Long>,
    includeDownloadedOnly: Boolean,
): List<EpisodeItem> = if (!includeDownloadedOnly) {
    this
} else {
    filter { it.id in downloadedIds }
}
