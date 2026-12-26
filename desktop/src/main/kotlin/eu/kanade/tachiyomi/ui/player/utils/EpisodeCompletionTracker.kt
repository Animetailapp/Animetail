package eu.kanade.tachiyomi.ui.player.utils

/**
 * 1:1 desktop port of Android's `EpisodeCompletionTracker`.
 * Ensures each episode triggers completion/tracker updates only once per playback until another
 * episode is loaded.
 */
class EpisodeCompletionTracker {

    private var completedEpisodeId: Long? = null

    fun onEpisodeLoaded(episodeId: Long?) {
        if (episodeId != completedEpisodeId) completedEpisodeId = null
    }

    fun complete(episodeId: Long?): Boolean {
        if (episodeId == completedEpisodeId) return false
        completedEpisodeId = episodeId
        return true
    }
}
