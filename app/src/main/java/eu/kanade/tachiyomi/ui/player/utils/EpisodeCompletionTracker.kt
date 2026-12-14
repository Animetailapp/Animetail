package eu.kanade.tachiyomi.ui.player.utils

/**
 * Tells when the loaded episode reaches the seen threshold for the first time. Positions keep
 * coming past the threshold, and completing more than once updates the trackers on every tick.
 */
internal class EpisodeCompletionTracker {

    private var completedEpisodeId: Long? = null

    /**
     * Call whenever an episode is loaded. Loading the one that was just completed again (a server
     * or quality change) keeps it completed; any other episode can complete again later.
     */
    fun onEpisodeLoaded(episodeId: Long?) {
        if (episodeId != completedEpisodeId) completedEpisodeId = null
    }

    /** Whether [episodeId] completes now; true only once until another episode is loaded. */
    fun complete(episodeId: Long?): Boolean {
        if (episodeId == completedEpisodeId) return false
        completedEpisodeId = episodeId
        return true
    }
}
