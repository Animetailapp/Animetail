package eu.kanade.tachiyomi.ui.player.cache

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Pure JVM background segment prefetcher matching Android's `SegmentPrefetcher`.
 */
class SegmentPrefetcher(
    private val scope: CoroutineScope,
    private val maxAhead: Int = 3,
    private val fetchSegment: suspend (String) -> Unit,
) {
    private val jobs = LinkedHashMap<String, Job>()

    @Synchronized
    fun prefetch(urls: List<String>) {
        urls.take(maxAhead).forEach { url ->
            if (url in jobs) return@forEach
            val job = scope.launch {
                runCatching { fetchSegment(url) }
            }
            jobs[url] = job
            job.invokeOnCompletion {
                synchronized(this@SegmentPrefetcher) { jobs.remove(url) }
            }
        }
    }

    @Synchronized
    fun cancelAll() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
    }
}
