package eu.kanade.tachiyomi.ui.player.loader

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Pure JVM next-episode preloader matching Android's `NextEpisodePreloader`.
 */
class NextEpisodePreloader(
    private val scope: CoroutineScope,
) {
    private var preloadJob: Job? = null
    private var preloadedEpisodeId: Long? = null

    @Synchronized
    fun preload(episodeId: Long, loader: suspend () -> Unit) {
        if (preloadedEpisodeId == episodeId && preloadJob?.isActive == true) return
        preloadJob?.cancel()
        preloadedEpisodeId = episodeId
        preloadJob = scope.launch {
            runCatching { loader() }
        }
    }

    @Synchronized
    fun cancel() {
        preloadJob?.cancel()
        preloadJob = null
        preloadedEpisodeId = null
    }
}
