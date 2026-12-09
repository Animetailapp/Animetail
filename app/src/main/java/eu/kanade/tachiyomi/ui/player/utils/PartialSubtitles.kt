package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack

/**
 * Subtitle tracks that only cover signs, songs or forced lines instead of the dialogue. Picked by
 * default they look like the video has no subtitles.
 */
object PartialSubtitles {

    private val PARTIAL = Regex(
        """\b(signs?|songs?|forced|karaoke|lyrics|carteles|canciones|forzados?)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun isPartial(track: VideoTrack): Boolean = PARTIAL.containsMatchIn(track.name)

    /** [tracks] with the complete ones first, otherwise in the same order. */
    fun completeFirst(tracks: List<VideoTrack>): List<VideoTrack> = tracks.sortedBy(::isPartial)
}
