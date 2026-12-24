package eu.kanade.tachiyomi.ui.player.cache

import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class SegmentPrefetcherTest {

    private val segments = (1..6).map { "https://cdn.example/seg-$it.ts".toHttpUrl() }
    private val downloaded: MutableList<String> = Collections.synchronizedList(mutableListOf())
    private val cached = mutableSetOf<HttpUrl>()

    @Test
    fun `the segments after the played one are downloaded`() {
        val done = CountDownLatch(2)
        val prefetcher = SegmentPrefetcher(
            download = { url, _, _ ->
                downloaded += url.encodedPath
                done.countDown()
            },
            isCached = { it in cached },
            segmentsAhead = 3,
        )
        cached += segments[2]
        prefetcher.registerPlaylist(segments)

        prefetcher.onSegmentPlayed(segments[0], Headers.headersOf())

        done.await(5, TimeUnit.SECONDS)
        segments.take(5).forEach { prefetcher.onSegmentRequested(it) { true } }
        assertEquals(setOf("/seg-2.ts", "/seg-4.ts"), downloaded.toSet())
    }

    @Test
    fun `unknown urls and failed downloads are ignored`() {
        val prefetcher = SegmentPrefetcher(
            download = { _, _, _ -> error("offline") },
            isCached = { false },
        )
        prefetcher.registerPlaylist(segments)

        prefetcher.onSegmentPlayed("https://cdn.example/other.ts".toHttpUrl(), Headers.headersOf())
        prefetcher.onSegmentPlayed(segments[4], Headers.headersOf())
        prefetcher.onSegmentRequested(segments[5]) { true }
    }

    @Test
    fun `a prefetch the player reaches is stopped and its thread is done storing`() {
        val started = CountDownLatch(1)
        val stored = AtomicBoolean()
        val prefetcher = SegmentPrefetcher(
            download = { _, _, _ ->
                started.countDown()
                try {
                    Thread.sleep(60_000)
                } finally {
                    stored.set(true)
                }
            },
            isCached = { false },
            segmentsAhead = 1,
        )
        prefetcher.registerPlaylist(segments)
        prefetcher.onSegmentPlayed(segments[0], Headers.headersOf())
        started.await(5, TimeUnit.SECONDS)

        prefetcher.onSegmentRequested(segments[1]) { true }

        assertTrue(stored.get())
    }

    @Test
    fun `jumping ahead stops the prefetches left behind, also the waiting ones`() {
        val started = CountDownLatch(1)
        val interrupted = CountDownLatch(1)
        val prefetcher = SegmentPrefetcher(
            download = { url, _, _ ->
                downloaded += url.encodedPath
                started.countDown()
                if (url == segments[1]) {
                    try {
                        Thread.sleep(60_000)
                    } catch (e: InterruptedException) {
                        interrupted.countDown()
                    }
                }
            },
            isCached = { false },
            segmentsAhead = 2,
            parallelism = 1,
        )
        prefetcher.registerPlaylist(segments)
        prefetcher.onSegmentPlayed(segments[0], Headers.headersOf())
        started.await(5, TimeUnit.SECONDS)

        prefetcher.onSegmentRequested(segments[5]) { true }

        assertTrue(interrupted.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("/seg-2.ts"), downloaded.toList())
    }

    @Test
    fun `a prefetch without any data yet is not stopped`() {
        val started = CountDownLatch(1)
        val receivesData = CountDownLatch(1)
        val stopped = AtomicBoolean()
        val prefetcher = SegmentPrefetcher(
            download = { _, _, onResumable ->
                started.countDown()
                try {
                    receivesData.await()
                    onResumable()
                    Thread.sleep(60_000)
                } finally {
                    stopped.set(true)
                }
            },
            isCached = { false },
            segmentsAhead = 1,
        )
        prefetcher.registerPlaylist(segments)
        prefetcher.onSegmentPlayed(segments[0], Headers.headersOf())
        started.await(5, TimeUnit.SECONDS)

        val request = thread { prefetcher.onSegmentRequested(segments[1]) { false } }
        request.join(1_000)
        assertFalse(stopped.get())

        receivesData.countDown()
        request.join(2_000)
        assertTrue(stopped.get())
    }
}
