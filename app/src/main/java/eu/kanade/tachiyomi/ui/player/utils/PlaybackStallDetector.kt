package eu.kanade.tachiyomi.ui.player.utils

/**
 * Detects a video that never starts playing: handed to mpv, but no playback progress for
 * [timeoutSeconds] seconds of not being paused by the user. A dead stream often doesn't end with
 * an error; mpv keeps waiting for data and the player sits at 00:00.
 *
 * Driven by the player: [start] when a video is loaded, [onPlaybackRestart] and [onPosition]
 * from mpv, [suspend] and [resume] while the player is in the background, and [tick] once a
 * second.
 */
class PlaybackStallDetector(private val timeoutSeconds: Int) {

    private var active = false
    private var stalledSeconds = 0
    private var loadingSeconds = 0
    private var restartPosition: Float? = null
    private var suspended = false

    /** Whether the current video is still being watched; false once it played, stalled or stopped. */
    val isActive: Boolean
        @Synchronized get() = active

    /** A new video was handed to mpv. */
    @Synchronized
    fun start() {
        active = true
        stalledSeconds = 0
        loadingSeconds = 0
        restartPosition = null
    }

    @Synchronized
    fun stop() {
        active = false
    }

    /**
     * The player went to the background, where mpv is paused and its events are dropped, so the
     * time there doesn't count.
     */
    @Synchronized
    fun suspend() {
        suspended = true
    }

    /** Back in the foreground: the video gets a full timeout again. */
    @Synchronized
    fun resume() {
        suspended = false
        stalledSeconds = 0
    }

    /**
     * mpv is ready to play from [position], after loading the file or a seek. Progress is measured
     * from the latest one, so a seek back doesn't look like a stall.
     */
    @Synchronized
    fun onPlaybackRestart(position: Float) {
        if (active) restartPosition = position
    }

    /**
     * mpv received part of the video it is still opening, such as one of the playlists of an HLS
     * stream. Streams that go through a slow extension server can need longer than the timeout to
     * open, so this restarts the count, up to [MAX_LOADING_TIMEOUTS] timeouts in total.
     */
    @Synchronized
    fun onLoadingProgress() {
        if (active && restartPosition == null && loadingSeconds < timeoutSeconds * MAX_LOADING_TIMEOUTS) {
            stalledSeconds = 0
        }
    }

    @Synchronized
    fun onPosition(position: Float) {
        val from = restartPosition ?: return
        if (position >= from + PROGRESS_SECONDS) active = false
    }

    /**
     * Counts one second, unless the user paused playback (a paused video doesn't advance).
     *
     * @return true once, when the video counts as stalled.
     */
    @Synchronized
    fun tick(pausedByUser: Boolean): Boolean {
        if (!active || suspended || pausedByUser) return false
        if (restartPosition == null) loadingSeconds++
        stalledSeconds++
        if (stalledSeconds < timeoutSeconds) return false
        active = false
        return true
    }

    private companion object {
        /** Playback that advanced this far has really started. */
        const val PROGRESS_SECONDS = 1f

        const val MAX_LOADING_TIMEOUTS = 4
    }
}
