package eu.kanade.tachiyomi.ui.player.cast.direct

/**
 * Tells which receiver status ends the video loaded last, once per load. Receivers may reuse a
 * media session id, and replaying or resuming a video reuses its content id, so neither marks a
 * new playback: only [onLoad] does.
 */
internal class DirectCastEndTracker {

    private var loadedContentId: String? = null
    private var awaitingEnd = false
    private var sawPlayback = false

    /** Whether the video loaded last hasn't ended yet, including while the receiver still loads it. */
    val isLoadedVideoActive: Boolean get() = awaitingEnd

    /** Call before sending a load, since the receiver may report on it before the load returns. */
    fun onLoad(contentId: String?) {
        loadedContentId = contentId
        awaitingEnd = true
        sawPlayback = false
    }

    /** A load that never reached the receiver leaves nothing to wait for. */
    fun onLoadFailed() {
        awaitingEnd = false
    }

    /**
     * Whether this status is the end of the loaded video. A finish or stop counts only after the
     * video was reported active, so the last status of what played before isn't taken for it;
     * a failure may come straight away.
     */
    fun isEnd(contentId: String?, ended: Boolean, failed: Boolean): Boolean {
        if (!awaitingEnd || !isLoadedContent(contentId)) return false
        if (!ended) {
            sawPlayback = true
            return false
        }
        if (!sawPlayback && !failed) return false
        awaitingEnd = false
        return true
    }

    private fun isLoadedContent(contentId: String?): Boolean =
        loadedContentId == null || contentId == null || contentId == loadedContentId
}
