package eu.kanade.tachiyomi.ui.player.cache

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds

class VideoCacheProxyTest {

    @TempDir
    lateinit var dir: File

    private val cachedContent = ByteArray(30) { it.toByte() }

    // Same size as the cached video, other bytes: a different file behind the new link.
    private val newContent = ByteArray(30) { (100 + it).toByte() }

    @Test
    fun `a new link of the same size isn't trusted when the cached start is missing`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        store.resource(CACHE_KEY).apply {
            writeInfo(CachedResourceInfo(cachedContent.size.toLong(), "video/mp4", "https://cdn.example/old.mp4"))
            writeBlock(1, cachedContent.copyOfRange(10, 20), 10)
        }
        // Its server runs on a daemon thread, so it doesn't outlive the test run.
        val videoProxy = VideoCacheProxy(upstreamServing(newContent), store)

        val proxyUrl = videoProxy.proxyUrl("https://cdn.example/new.mp4", CACHE_KEY)!!
        // Seeking into the cached block, the stale bytes would be served from disk.
        val request = Request.Builder().url(proxyUrl).header("Range", "bytes=10-19").build()
        val played = OkHttpClient().newCall(request).execute().use { it.body.bytes() }

        assertArrayEquals(newContent.copyOfRange(10, 20), played)
    }

    @Test
    fun `reading goes on when the server answers a range with the whole file`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        val url = "http://localhost:4000/segment.ts"
        store.resource(CACHE_KEY).apply {
            writeInfo(CachedResourceInfo(cachedContent.size.toLong(), "video/mp4", url))
            writeBlock(0, cachedContent.copyOfRange(0, 10), 10)
        }
        val videoProxy = VideoCacheProxy(upstreamServing(cachedContent, ignoresRange = true), store)

        val proxyUrl = videoProxy.proxyUrl(url, CACHE_KEY)!!
        val played = OkHttpClient().newCall(Request.Builder().url(proxyUrl).build()).execute()
            .use { it.body.bytes() }

        assertArrayEquals(cachedContent, played)
    }

    @Test
    fun `retries transient IOException on initial GET and HEAD when retryFailedParts is enabled`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        val attempts = AtomicInteger()
        val client = transientFailureClient(cachedContent, failuresBeforeSuccess = 1, attempts = attempts)

        // Cached path
        val cachedProxy = VideoCacheProxy(client, store, retryFailedParts = { true })
        val cachedUrl = cachedProxy.proxyUrl("https://cdn.example/cached.mp4")!!
        val headResponse = OkHttpClient().newCall(Request.Builder().url(cachedUrl).head().build()).execute()
        assertEquals(200, headResponse.code)
        assertEquals(2, attempts.get())
        headResponse.close()

        attempts.set(0)
        val body = OkHttpClient().newCall(Request.Builder().url(cachedUrl).build()).execute()
            .use { it.body.bytes() }
        assertArrayEquals(cachedContent, body)
        assertEquals(2, attempts.get())
        cachedProxy.stop()

        // Pass-through path (caching disabled)
        attempts.set(0)
        val passThroughProxy = VideoCacheProxy(
            client,
            store,
            cachingEnabled = { false },
            retryFailedParts = { true },
        )
        val passThroughUrl = passThroughProxy.proxyUrl("https://cdn.example/passthrough.mp4")!!
        val passThroughBody = OkHttpClient().newCall(Request.Builder().url(passThroughUrl).build()).execute()
            .use { it.body.bytes() }
        assertArrayEquals(cachedContent, passThroughBody)
        assertEquals(2, attempts.get())
        passThroughProxy.stop()
    }

    @Test
    fun `cached playlist is served immediately without retrying upstream failures`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        val playlistUrl = "https://cdn.example/master.m3u8"
        val playlistBody = "#EXTM3U\n#EXT-X-ENDLIST\n"
        store.resource(playlistUrl.toHttpUrl().storageKey()).writePlaylist(
            CachedPlaylist(playlistUrl, "application/vnd.apple.mpegurl", playlistBody),
        )
        val attempts = AtomicInteger()
        val failingClient = OkHttpClient.Builder()
            .addInterceptor { _ ->
                attempts.incrementAndGet()
                throw IOException("Offline")
            }
            .build()
        val proxy = VideoCacheProxy(failingClient, store, retryFailedParts = { true })

        val proxyUrl = proxy.proxyUrl(playlistUrl)!!
        val response = OkHttpClient().newCall(Request.Builder().url(proxyUrl).build()).execute()

        assertEquals(200, response.code)
        assertEquals(1, attempts.get())
        response.close()
        proxy.stop()
    }

    @Test
    fun `isIdle tracks request activity and server lifecycle`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        val proxy = VideoCacheProxy(upstreamServing(cachedContent), store)
        assertTrue(proxy.isIdle(60_000L))

        val proxyUrl = proxy.proxyUrl("https://cdn.example/video.mp4")!!
        OkHttpClient().newCall(Request.Builder().url(proxyUrl).build()).execute().use { it.body.bytes() }

        assertFalse(proxy.isIdle(60_000L, nowMs = System.currentTimeMillis()))
        // The server closes the request on its own thread, maybe after the client has read everything.
        val deadline = System.nanoTime() + 5.seconds.inWholeNanoseconds
        while (!proxy.isIdle(60_000L, System.currentTimeMillis() + 61_000L) && System.nanoTime() < deadline) {
            Thread.sleep(10)
        }
        assertTrue(proxy.isIdle(60_000L, nowMs = System.currentTimeMillis() + 61_000L))

        proxy.stop()
        assertTrue(proxy.isIdle(60_000L, nowMs = System.currentTimeMillis()))
    }

    private fun transientFailureClient(
        content: ByteArray,
        failuresBeforeSuccess: Int,
        attempts: AtomicInteger,
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            if (attempts.incrementAndGet() <= failuresBeforeSuccess) {
                throw IOException("Transient error")
            }
            val request = chain.request()
            val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1).message("")
            if (request.method == "HEAD") {
                return@addInterceptor response.code(200)
                    .header("Content-Length", content.size.toString())
                    .body(ByteArray(0).toResponseBody(VIDEO))
                    .build()
            }
            val range = request.header("Range")?.let(ByteRange::parse)
            if (range != null) {
                val end = minOf(range.end ?: content.lastIndex.toLong(), content.lastIndex.toLong())
                response.code(206)
                    .header("Content-Range", "bytes ${range.start}-$end/${content.size}")
                    .body(content.copyOfRange(range.start.toInt(), end.toInt() + 1).toResponseBody(VIDEO))
                    .build()
            } else {
                response.code(200)
                    .header("Content-Length", content.size.toString())
                    .body(content.toResponseBody(VIDEO))
                    .build()
            }
        }
        .build()

    // Answers HEAD and range requests for [content] the way video hosts do, without a network.
    private fun upstreamServing(
        content: ByteArray,
        ignoresRange: Boolean = false,
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(
            Interceptor { chain ->
                val request = chain.request()
                val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1).message("")
                if (request.method == "HEAD") {
                    return@Interceptor response.code(200)
                        .header("Content-Length", content.size.toString())
                        .body(ByteArray(0).toResponseBody(VIDEO))
                        .build()
                }
                if (ignoresRange) {
                    return@Interceptor response.code(200).body(content.toResponseBody(VIDEO)).build()
                }
                val range = request.header("Range")?.let(ByteRange::parse) ?: ByteRange(0, null)
                val end = minOf(range.end ?: content.lastIndex.toLong(), content.lastIndex.toLong())
                response.code(206)
                    .header("Content-Range", "bytes ${range.start}-$end/${content.size}")
                    .body(content.copyOfRange(range.start.toInt(), end.toInt() + 1).toResponseBody(VIDEO))
                    .build()
            },
        )
        .build()

    companion object {
        private const val CACHE_KEY = "source|episode|Voe|Voe"
        private val VIDEO = "video/mp4".toMediaType()
    }
}
