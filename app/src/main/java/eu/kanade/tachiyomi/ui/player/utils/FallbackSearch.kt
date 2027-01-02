package eu.kanade.tachiyomi.ui.player.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/**
 * Runs the player's search for an episode on the anime's fallback sources, one at a time, in
 * [scope] so it ends with the player.
 *
 * Every hoster extraction that runs out of videos reports it, so a report while a search runs is
 * dropped. A search that found a source calls `handOff` right before it loads that source's
 * hosters: from then on, their failures may start the search for the next source.
 */
class FallbackSearch(
    private val scope: CoroutineScope,
    private val context: CoroutineContext = Dispatchers.IO,
) {
    private val lock = Any()
    private var job: Job? = null
    private var searching = false

    /**
     * Starts [search] unless one is running; with [restart], a running one is cancelled instead,
     * as when the episode's hosters couldn't be listed at all.
     *
     * @return whether [search] was started.
     */
    fun start(restart: Boolean = false, search: suspend (handOff: () -> Unit) -> Unit): Boolean {
        synchronized(lock) {
            if (searching && !restart) return false
            job?.cancel()
            searching = true
            lateinit var started: Job
            started = scope.launch(context, start = CoroutineStart.LAZY) {
                try {
                    search { release(started) }
                } finally {
                    release(started)
                }
            }
            job = started
            started.start()
            return true
        }
    }

    /** Cancels the running search, e.g. waiting on the user to confirm a match. */
    fun cancel() {
        synchronized(lock) {
            job?.cancel()
            job = null
            searching = false
        }
    }

    // A search cancelled by a restart must not end the one that replaced it
    private fun release(search: Job) {
        synchronized(lock) {
            if (job === search) searching = false
        }
    }
}
