package eu.kanade.tachiyomi.ui.player.utils

/**
 * Tells a video that really ended from one whose stream broke. When the demuxer hits a broken or
 * truncated stream it reports end of file, and with keep-open mpv then jumps to the last frame by
 * itself: without this the player would save that jump as progress, mark the episode seen and
 * autoplay the next one.
 *
 * Driven by the player: [start] when a video is handed to mpv, [onStartPosition] once its start
 * position is set, [onSeekRequested] for every seek
 * the app asks for, [onPlaybackRestart] and [onPosition] from mpv, and [endedEarly] once mpv
 * reports the end of the file.
 */
class PlaybackEarlyEndDetector(
    private val maxJumpSeconds: Float = 30f,
    private val endMarginSeconds: Float = 60f,
) {

    private var lastPosition: Float? = null
    private var seekRequested = false
    private var jumpedToEnd = false

    @Synchronized
    fun start() {
        lastPosition = null
        seekRequested = false
        jumpedToEnd = false
    }

    /**
     * The video will start playing from [position]. mpv's events arrive late, so the position read
     * at the first playback restart can already be the jump: the start is the reference until then.
     */
    @Synchronized
    fun onStartPosition(position: Float) {
        lastPosition = position
    }

    /** The app asked mpv to seek, so the next position change is expected. */
    @Synchronized
    fun onSeekRequested() {
        seekRequested = true
        jumpedToEnd = false
    }

    /** mpv is ready to play from [position], after loading the file or a seek. */
    @Synchronized
    fun onPlaybackRestart(position: Float, duration: Float) {
        // The jump was the previous video's last position, which arrived after this one was started
        if (!isAtEnd(position, duration)) jumpedToEnd = false
        if (!isUnaskedJumpToEnd(position, duration)) {
            seekRequested = false
            lastPosition = position
        }
    }

    /**
     * mpv reached [position]. Returns false for a jump nobody asked for, which must not count as
     * watched time.
     */
    @Synchronized
    fun onPosition(position: Float, duration: Float): Boolean {
        if (isUnaskedJumpToEnd(position, duration)) return false
        if (lastPosition != null) lastPosition = position
        return true
    }

    // Lua can seek directly in mpv. A large jump is only suspect when it lands on the final frame.
    // time-pos is observed in whole seconds, so allow for that rounding.
    private fun isUnaskedJumpToEnd(position: Float, duration: Float): Boolean {
        if (jumpedToEnd) return true
        val last = lastPosition ?: return false
        if (seekRequested || position - last <= maxJumpSeconds) return false
        jumpedToEnd = isAtEnd(position, duration)
        return jumpedToEnd
    }

    private fun isAtEnd(position: Float, duration: Float) = duration > 0 && position >= duration - 1f

    /** Whether the end of file mpv reported came before the video's last [endMarginSeconds]. */
    @Synchronized
    fun endedEarly(duration: Float): Boolean {
        if (jumpedToEnd) return true
        val last = lastPosition ?: return false
        return duration > 0 && duration - last > endMarginSeconds
    }
}
