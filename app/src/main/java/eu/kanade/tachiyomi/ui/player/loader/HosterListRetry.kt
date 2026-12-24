package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.network.HttpException
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Waits before each new request for the hoster list of an episode that came back without servers. */
internal val HOSTER_LIST_RETRY_DELAYS = listOf(1.seconds, 3.seconds)

/**
 * Whether the list holds no server to play: no hosters at all, or, for extensions without hosters,
 * only the placeholder hoster with no videos.
 */
internal fun List<Hoster>.hasNoServers(): Boolean = all { it.videoList?.isEmpty() == true }

/**
 * Runs [fetch] again after each of [delays] while it returns no servers or fails for a reason that
 * can pass. Busy sites can answer the episode page without its server list, time out or answer
 * 503, and the same request works moments later. The last attempt's result or error is returned
 * as is.
 */
internal suspend fun fetchHostersRetrying(delays: List<Duration>, fetch: suspend () -> List<Hoster>): List<Hoster> {
    for (wait in delays) {
        val hosters = try {
            fetch()
        } catch (e: Exception) {
            if (!e.mayPass()) throw e
            null
        }
        if (hosters != null && !hosters.hasNoServers()) return hosters
        delay(wait)
    }
    return fetch()
}

// 429 and 509 (bandwidth quota) aren't retried: asking again a second later only extends the limit.
private fun Exception.mayPass(): Boolean = when (this) {
    is IOException -> true
    is HttpException -> code >= 500 && code != 509
    else -> false
}
