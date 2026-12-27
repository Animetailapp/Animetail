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
    private var jumpedFrom: Float? = null

    @Synchronized
    fun start() {
        lastPosition = null
        seekRequested = false
        jumpedFrom = null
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
    }

    /** mpv is ready to play from [position], after loading the file or a seek. */
    @Synchronized
    fun onPlaybackRestart(position: Float) {
        // The jump was the previous video's last position, which arrived after this one was started
        if (jumpedFrom?.let { position - it <= maxJumpSeconds } == true) jumpedFrom = null
        if (!isUnaskedJump(position)) {
            seekRequested = false
            lastPosition = position
        }
    }

    /**
     * mpv reached [position]. Returns false for a jump nobody asked for, which must not count as
     * watched time.
     */
    @Synchronized
    fun onPosition(position: Float): Boolean {
        if (isUnaskedJump(position)) return false
        if (lastPosition != null) lastPosition = position
        return true
    }

    // mpv's jump to the last frame comes with a playback restart of its own, before or after the
    // position change, so both paths check it.
    private fun isUnaskedJump(position: Float): Boolean {
        if (jumpedFrom != null) return true
        val last = lastPosition ?: return false
        if (seekRequested || position - last <= maxJumpSeconds) return false
        jumpedFrom = last
        return true
    }

    /** Whether the end of file mpv reported came before the video's last [endMarginSeconds]. */
    @Synchronized
    fun endedEarly(duration: Float): Boolean {
        if (jumpedFrom != null) return true
        val last = lastPosition ?: return false
        return duration > 0 && duration - last > endMarginSeconds
    }
}
