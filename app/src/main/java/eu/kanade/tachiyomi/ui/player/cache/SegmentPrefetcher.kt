package eu.kanade.tachiyomi.ui.player.cache

import logcat.LogPriority
import okhttp3.Call
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.Request
import tachiyomi.core.common.util.system.logcat
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

/**
 * Downloads the next segments of an HLS playlist into the cache while the current one plays,
 * several at a time. mpv requests segments one by one at playback speed, so on a slow host every
 * segment would otherwise start downloading only when it's needed.
 *
 * Prefetching starts once a segment was fully sent to the player: segments that are only probed
 * when opening a video don't trigger it, and it never competes with the segment being waited for.
 *
 * @param download stores a whole resource in the cache; it may throw, the player then simply
 * downloads that segment itself. It has to make its requests with `calls`, which are cancelled when it is stopped, and
 * calls `onResumable` once it has bytes that are kept in that case.
 */
class SegmentPrefetcher(
    private val client: Call.Factory,
    private val download: (url: HttpUrl, headers: Headers, calls: Call.Factory, onResumable: () -> Unit) -> Unit,
    private val isCached: (url: HttpUrl) -> Boolean,
    private val segmentsAhead: Int = DEFAULT_SEGMENTS_AHEAD,
    parallelism: Int = DEFAULT_PARALLELISM,
) {
    private val executor = Executors.newFixedThreadPool(parallelism) { task ->
        Thread(task, "VideoCachePrefetch").apply { isDaemon = true }
    }
    private val inFlight = ConcurrentHashMap<String, Prefetch>()

    private class Prefetch(val segments: List<HttpUrl>, val index: Int, client: Call.Factory) {
        lateinit var future: Future<*>
        val calls = CancellableCalls(client)

        @Volatile
        var isRunning = false

        @Volatile
        var isResumable = false
        private val stopped = CountDownLatch(1)

        fun run(download: () -> Unit) {
            isRunning = true
            try {
                download()
            } finally {
                stopped.countDown()
            }
        }

        fun cancel() {
            // Interrupted first, so the failed read of a cancelled call isn't retried.
            future.cancel(true)
            calls.cancel()
        }

        // A cancelled Future is done at once, while its download may still be storing what it received.
        fun awaitStopped(millis: Long): Boolean = stopped.await(millis, TimeUnit.MILLISECONDS)
    }

    // Interrupting a thread doesn't stop a blocking read of a running call.
    private class CancellableCalls(private val client: Call.Factory) : Call.Factory {
        private val calls = mutableListOf<Call>()
        private var isCancelled = false

        @Synchronized
        override fun newCall(request: Request): Call = client.newCall(request).also { call ->
            if (isCancelled) call.cancel() else calls += call
        }

        @Synchronized
        fun cancel() {
            isCancelled = true
            calls.forEach(Call::cancel)
        }
    }

    // Position of each known segment in its playlist; only the latest playlists are kept.
    private val positions = object : LinkedHashMap<String, Pair<List<HttpUrl>, Int>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<List<HttpUrl>, Int>>?) =
            size > MAX_KNOWN_SEGMENTS
    }

    fun registerPlaylist(segments: List<HttpUrl>) {
        synchronized(positions) {
            segments.forEachIndexed { index, url -> positions[url.toString()] = segments to index }
        }
    }

    /** Starts downloading the segments that follow [url], if it belongs to a known playlist. */
    fun onSegmentPlayed(url: HttpUrl, headers: Headers) {
        val (segments, index) = synchronized(positions) { positions[url.toString()] } ?: return
        for (nextIndex in index + 1..minOf(index + segmentsAhead, segments.lastIndex)) {
            val next = segments[nextIndex]
            val key = next.toString()
            if (inFlight.containsKey(key) || isCached(next)) continue
            inFlight.computeIfAbsent(key) {
                Prefetch(segments, nextIndex, client).apply {
                    future = executor.submit {
                        try {
                            run { if (!isCached(next)) download(next, headers, calls) { isResumable = true } }
                        } catch (e: Exception) {
                            logcat(LogPriority.DEBUG, e) { "Couldn't prefetch $next" }
                        } finally {
                            inFlight.remove(key, this)
                        }
                    }
                }
            }
        }
    }

    /** Stops the running downloads and forgets the playlists, e.g. when the player closes. */
    fun cancelAll() {
        inFlight.values.forEach(Prefetch::cancel)
        inFlight.clear()
        synchronized(positions) { positions.clear() }
    }

    /**
     * Makes way for the player, which is about to read [url]: a prefetch of it is stopped so the player goes on from
     * the bytes it stored. The player gets nothing while a prefetch runs, and on a slow host it would give up before
     * the whole segment is there. Prefetches the player has jumped away from are stopped too.
     *
     * @param hasStoredStart whether an earlier download left the start of [url] in the cache. Without it, a prefetch
     * that hasn't received anything yet is waited for: stopping it would only make the player ask again.
     */
    fun onSegmentRequested(url: HttpUrl, hasStoredStart: () -> Boolean) {
        cancelOutOfReach(url)
        val prefetch = inFlight[url.toString()] ?: return
        if (prefetch.isRunning) {
            // One about to finish isn't worth another connection.
            if (prefetch.awaitStopped(FINISH_GRACE_MILLIS)) return
            repeat(RESUMABLE_CHECKS) {
                if (!prefetch.isResumable && !hasStoredStart() && prefetch.awaitStopped(RESUMABLE_CHECK_MILLIS)) return
            }
        }
        cancel(url.toString(), prefetch)
        if (prefetch.isRunning) prefetch.awaitStopped(STOP_WAIT_MILLIS)
    }

    private fun cancelOutOfReach(url: HttpUrl) {
        val (segments, index) = synchronized(positions) { positions[url.toString()] } ?: return
        inFlight.forEach { (key, prefetch) ->
            if (prefetch.segments === segments && prefetch.index !in index..index + segmentsAhead) cancel(key, prefetch)
        }
    }

    private fun cancel(key: String, prefetch: Prefetch) {
        prefetch.cancel()
        // One that hadn't started never gets to remove itself.
        inFlight.remove(key, prefetch)
    }

    companion object {
        // About 40 seconds with the usual 10 second segments, close to ExoPlayer's default buffer.
        private const val DEFAULT_SEGMENTS_AHEAD = 4
        private const val DEFAULT_PARALLELISM = 3
        private const val MAX_KNOWN_SEGMENTS = 5000
        private const val FINISH_GRACE_MILLIS = 300L
        private const val STOP_WAIT_MILLIS = 1000L

        // 4 seconds in all, well under the player's 10 second timeout.
        private const val RESUMABLE_CHECKS = 40
        private const val RESUMABLE_CHECK_MILLIS = 100L
    }
}
