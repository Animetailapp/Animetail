package eu.kanade.tachiyomi.ui.player.cast.direct

/**
 * 1:1 desktop port of Android's `DirectCastEndTracker`.
 */
class DirectCastEndTracker {

    private var loadedContentId: String? = null
    private var awaitingEnd = false
    private var sawPlayback = false

    val isLoadedVideoActive: Boolean get() = awaitingEnd

    fun onLoad(contentId: String?) {
        loadedContentId = contentId
        awaitingEnd = true
        sawPlayback = false
    }

    fun onLoadFailed() {
        awaitingEnd = false
    }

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
