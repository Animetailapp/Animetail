package eu.kanade.tachiyomi.ui.download.library.domain

/**
 * Sorts items the way they are played: sources list the newest first ([sourceOrder] 0), while the player and the
 * title screen go from the oldest.
 */
internal fun <T> List<T>.inPlaybackOrder(sourceOrder: (T) -> Long): List<T> = sortedByDescending(sourceOrder)

/** The [selected] ids in the order of [itemsInPlaybackOrder], whatever order they were picked in. */
internal fun selectionInPlaybackOrder(itemsInPlaybackOrder: List<Long>, selected: Set<Long>): List<Long> =
    itemsInPlaybackOrder.filter { it in selected }

/** Where a tapped download opens. */
internal enum class DownloadOpenTarget { Cast, Player, Reader }

/**
 * A tapped episode goes to the connected cast device when tap to cast is on ([castsTappedEpisodes]), as in the
 * library, unless a player was picked from its menu ([externalPlayer] not null).
 */
internal fun downloadOpenTarget(anime: Boolean, externalPlayer: Boolean?, castsTappedEpisodes: Boolean) = when {
    !anime -> DownloadOpenTarget.Reader
    externalPlayer == null && castsTappedEpisodes -> DownloadOpenTarget.Cast
    else -> DownloadOpenTarget.Player
}

/**
 * Columns of the downloaded titles grid: as many cards of at least [minCellWidth] as fit, never fewer than two, so a
 * landscape phone doesn't split the titles into thin columns and a narrow phone keeps two.
 */
internal fun downloadedTitleColumns(availableWidth: Int, minCellWidth: Int, spacing: Int): Int =
    ((availableWidth + spacing) / (minCellWidth + spacing)).coerceAtLeast(2)
