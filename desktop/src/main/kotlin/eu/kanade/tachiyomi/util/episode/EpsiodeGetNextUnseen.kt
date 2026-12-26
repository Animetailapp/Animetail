package eu.kanade.tachiyomi.util.episode

import com.animetail.desktop.data.EpisodeItem

fun List<EpisodeItem>.getNextUnseen(sortDescending: Boolean = false): EpisodeItem? =
    if (sortDescending) findLast { !it.seen } else find { !it.seen }

fun List<EpisodeItem>.getUnseenInWatchOrder(sortDescending: Boolean = false): List<EpisodeItem> {
    val unseen = filterNot { it.seen }
    return if (sortDescending) unseen.reversed() else unseen
}
