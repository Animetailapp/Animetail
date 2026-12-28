package eu.kanade.tachiyomi.ui.player.utils

import tachiyomi.domain.items.episode.model.Episode

// The position is saved once a second, and autoplay or skipping the ending can leave it a bit earlier.
private const val FINISHED_MARGIN_MS = 5_000L

/**
 * Where to start playing the episode, in milliseconds. A seen episode starts over unless [keepSeenPosition], and
 * also then if it was watched to its end: from there mpv may decode the whole video before it shows anything.
 */
internal fun Episode.resumePositionMs(keepSeenPosition: Boolean): Long {
    val finished = totalSeconds > 0 && lastSecondSeen >= totalSeconds - FINISHED_MARGIN_MS
    return if (seen && (!keepSeenPosition || finished)) 0L else lastSecondSeen
}
