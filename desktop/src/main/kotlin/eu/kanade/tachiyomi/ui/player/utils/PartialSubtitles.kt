package eu.kanade.tachiyomi.ui.player.utils

import com.animetail.desktop.player.MpvTrack

/**
 * 1:1 desktop port of Android's `PartialSubtitles`.
 * Detects subtitle tracks that only cover signs, songs, or forced lines so complete dialogue tracks
 * are picked before them by default.
 */
object PartialSubtitles {

    private val PARTIAL = Regex(
        """\b(signs?|songs?|forced|karaoke|lyrics|carteles|canciones|forzados?)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun isPartial(track: MpvTrack): Boolean = PARTIAL.containsMatchIn(track.title)

    fun completeFirst(tracks: List<MpvTrack>): List<MpvTrack> = tracks.sortedBy(::isPartial)
}
