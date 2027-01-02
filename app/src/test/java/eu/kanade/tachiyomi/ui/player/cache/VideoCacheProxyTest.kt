package eu.kanade.tachiyomi.ui.player.cache

import eu.kanade.tachiyomi.animesource.model.Track
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.ByteString.Companion.encodeUtf8
import okio.ForwardingSource
import okio.buffer
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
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
    fun `a debrid notice is played without caching it as the video`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        val notice = "https://torrentio.example/videos/downloading_v3.mp4".toHttpUrl()
        val client = upstreamServing(newContent).newBuilder().apply {
            interceptors().add(0) { chain -> chain.proceed(chain.request().newBuilder().url(notice).build()) }
        }.build()
        val videoProxy = VideoCacheProxy(client, store)

        val proxyUrl = videoProxy.proxyUrl("https://torrentio.example/resolve/realdebrid/key/hash/0/a.mkv", CACHE_KEY)!!
        val request = Request.Builder().url(proxyUrl).header("Range", "bytes=0-").build()
        val played = OkHttpClient().newCall(request).execute().use { it.body.bytes() }

        assertArrayEquals(newContent, played)
        assertEquals(null, store.resource(CACHE_KEY).readInfo())
    }

    @Test
    fun `dropping a cast video deletes its playlist and the segments it lists`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        val playlistUrl = "https://cdn.example/index.m3u8"
        fun resource(url: String) = store.resource(url.toHttpUrl().storageKey())
        resource(playlistUrl).writePlaylist(
            CachedPlaylist(playlistUrl, null, "#EXTM3U\n#EXT-X-MAP:URI=\"init.mp4\"\n#EXTINF:10,\nseg-1.mp4\n"),
        )
        val stored = listOf("init.mp4", "seg-1.mp4", "other.mp4").map { resource("https://cdn.example/$it") }
        stored.forEach { it.writeBlock(0, cachedContent.copyOfRange(0, 10), 10) }
        val videoProxy = VideoCacheProxy(upstreamServing(newContent), store)

        videoProxy.dropCached(videoProxy.proxyUrl(playlistUrl)!!)

        assertEquals(null, resource(playlistUrl).readPlaylist())
        assertEquals(listOf(false, false, true), stored.map { it.hasBlock(0, 10) })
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
    fun `a proxy that hides its urls serves them without saying where they come from`() {
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)
        val sourceUrl = "https://cdn.example/secret/video.mp4"
        val proxy = VideoCacheProxy(upstreamServing(cachedContent), store, hidesUrls = true)

        val link = proxy.proxyUrl(sourceUrl)!!
        val played = OkHttpClient().newCall(Request.Builder().url(link).build()).execute().use { it.body.bytes() }
        // The way the other proxies name a video, which would let whoever has the link open anything through this one.
        val ownId = sourceUrl.encodeUtf8().base64Url()
        val forged = link.toHttpUrl().newBuilder().setPathSegment(1, ownId).build()
        val forgedCode = OkHttpClient().newCall(Request.Builder().url(forged).build()).execute().use { it.code }

        val other = store.resource("other video").apply {
            writePlaylist(CachedPlaylist("https://cdn.example/other.m3u8", null, "#EXTM3U"))
        }
        val withOtherKey = link.toHttpUrl().newBuilder()
            .setPathSegment(2, "other video".encodeUtf8().base64Url()).build()
        val playedWithOtherKey =
            OkHttpClient().newCall(Request.Builder().url(withOtherKey).build()).execute().use { it.body.bytes() }

        assertArrayEquals(cachedContent, playedWithOtherKey)
        assertTrue(other.readPlaylist() != null)
        assertArrayEquals(cachedContent, played)
        assertEquals(false, link.contains(ownId) || link.contains("cdn.example"))
        assertEquals(400, forgedCode)
        proxy.stop()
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
    fun `reopening a video soon doesn't ask for its playlist again`() {
        val requests = AtomicInteger()
        val proxy = VideoCacheProxy(answering(requests) { code(200).body(PLAYLIST.toResponseBody(HLS)) }, store())
        val playlistUrl = proxy.proxyUrl("https://cdn.example/index.m3u8", CACHE_KEY)!!

        val first = get(playlistUrl)
        val second = get(playlistUrl)
        assertEquals(first, second)
        assertEquals(1, requests.get())

        // A new link for the same video lists other segments
        get(proxy.proxyUrl("https://cdn.example/new/index.m3u8", CACHE_KEY)!!)
        assertEquals(2, requests.get())
        proxy.stop()
    }

    @Test
    fun `a refused segment makes the playlist be asked for again`() {
        val playlistRequests = AtomicInteger()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val response = Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("")
            if (chain.request().url.encodedPath.endsWith("m3u8")) {
                playlistRequests.incrementAndGet()
                response.code(200).body(PLAYLIST.toResponseBody(HLS)).build()
            } else {
                response.code(403).body("".toResponseBody(VIDEO)).build()
            }
        }.build()
        val proxy = VideoCacheProxy(client, store())
        val playlistUrl = proxy.proxyUrl("https://cdn.example/index.m3u8", CACHE_KEY)!!

        val segmentUrl = get(playlistUrl).lines().first { it.startsWith("http") }
        Thread.sleep(20)
        get(segmentUrl)
        get(playlistUrl)

        assertEquals(2, playlistRequests.get())
        proxy.stop()
    }

    @Test
    fun `a segment without a declared size is stored once it was read to the end`() {
        val requests = AtomicInteger()
        val client = answering(requests) {
            code(200).header("Transfer-Encoding", "chunked")
                .body(Buffer().write(cachedContent).asResponseBody(VIDEO, contentLength = -1))
        }
        val proxy = VideoCacheProxy(client, store())
        val segmentUrl = proxy.proxyUrl("https://cdn.example/seg-1.ts")!!

        repeat(2) {
            val played = OkHttpClient().newCall(Request.Builder().url(segmentUrl).build()).execute()
                .use { it.body.bytes() }
            assertArrayEquals(cachedContent, played)
        }

        assertEquals(1, requests.get())
        proxy.stop()
    }

    @Test
    fun `an older request doesn't take the connections back from the latest one`() {
        val content = Random(1).nextBytes(8 * MEGABYTE)
        val openEnded = ConcurrentLinkedQueue<Long>()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val range = ByteRange.parse(chain.request().header("Range")!!)!!
            val isOpenEnded = range.end == null || range.end >= content.size - 1L
            if (isOpenEnded) openEnded += range.start
            val end = range.end?.coerceAtMost(content.size - 1L) ?: (content.size - 1L)
            val body = content.copyOfRange(range.start.toInt(), end.toInt() + 1)
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("").code(206)
                .header("Content-Range", "bytes ${range.start}-$end/${content.size}")
                .body(SlowSource(body).buffer().asResponseBody(VIDEO, body.size.toLong()))
                .build()
        }.build()
        val proxy = VideoCacheProxy(
            client,
            VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = MEGABYTE),
            prefetchEnabled = { true },
        )
        val videoUrl = proxy.proxyUrl("https://cdn.example/video.mp4", CACHE_KEY)!!
        val player = OkHttpClient()

        val older = player.newCall(Request.Builder().url(videoUrl).header("Range", "bytes=0-").build()).execute()
        older.body.source().readByteArray(512 * 1024L)
        openEnded.clear()
        val latest = player.newCall(
            Request.Builder().url(videoUrl).header("Range", "bytes=${4 * MEGABYTE}-").build(),
        ).execute()
        val played = latest.use { it.body.source().readByteArray(MEGABYTE.toLong()) }
        older.close()

        assertArrayEquals(content.copyOfRange(4 * MEGABYTE, 5 * MEGABYTE), played)
        assertTrue(openEnded.none { it in 4L * MEGABYTE until 5L * MEGABYTE }, "Single connections at $openEnded")
        proxy.stop()
    }

    @Test
    fun `a slow host is read over several connections without storing the video`() {
        val content = Random(1).nextBytes(8 * MEGABYTE)
        val requested = ConcurrentLinkedQueue<ByteRange>()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val range = ByteRange.parse(chain.request().header("Range")!!)!!
            requested += range
            val end = range.endFor(content.size.toLong())
            val body = content.copyOfRange(range.start.toInt(), end.toInt() + 1)
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("").code(206)
                .header("Content-Range", "bytes ${range.start}-$end/${content.size}")
                .body(SlowSource(body).buffer().asResponseBody(VIDEO, body.size.toLong()))
                .build()
        }.build()
        val store = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = MEGABYTE)
        val proxy = VideoCacheProxy(client, store, cachingEnabled = { false })
        val start = 5 * MEGABYTE

        val played = OkHttpClient().newCall(
            Request.Builder().url(proxy.proxyUrl("https://cdn.example/video.mp4", CACHE_KEY)!!)
                .header("Range", "bytes=$start-").build(),
        ).execute().use { it.body.bytes() }

        assertArrayEquals(content.copyOfRange(start, content.size), played)
        assertTrue(requested.count { it.end != null } > 4)
        assertEquals(0L, store.sizeBytes())
        proxy.stop()
    }

    /** Hands out 16 KiB every 80 ms, around 200 KB/s. */
    private class SlowSource(content: ByteArray) : ForwardingSource(Buffer().write(content)) {
        override fun read(sink: Buffer, byteCount: Long): Long {
            Thread.sleep(80)
            return super.read(sink, minOf(byteCount, 16 * 1024L))
        }
    }

    private fun store() = VideoCacheStore(dir, { Long.MAX_VALUE }, blockSize = 10)

    private fun get(url: String): String =
        OkHttpClient().newCall(Request.Builder().url(url).build()).execute().use { it.body.string() }

    private fun answering(requests: AtomicInteger, answer: Response.Builder.() -> Response.Builder): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain ->
            requests.incrementAndGet()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("").answer().build()
        }.build()

    @Test
    fun `a video without sound is served with its audio under one URL`() {
        val proxy = VideoCacheProxy(upstreamServing(cachedContent), store())
        val video = proxy.proxyUrl("https://cdn.example/index-v1.m3u8")!!
        val audioUrl = "https://cdn.example/index-a1.m3u8"
        val audio = listOf(Track(audioUrl, "Audio"))

        val joined = proxy.playlistWithAudio(video, audio)!!

        val renditions = listOf(AudioRendition("Audio", proxy.proxyUrl(audioUrl)!!))
        assertEquals(HlsPlaylist.withAudio(video, renditions), get(joined))
        assertEquals(joined, proxy.playlistWithAudio(video, audio))
        assertEquals(null, proxy.playlistWithAudio(video, emptyList()))
        proxy.stop()
    }

    @Test
    fun `dropping a video joined with its audio drops both`() {
        val store = store()
        val urls = listOf("https://cdn.example/index-v1.m3u8", "https://cdn.example/index-a1.m3u8")
        val stored = urls.map { store.resource(it.toHttpUrl().storageKey()) }
        stored.forEach { it.writeBlock(0, cachedContent.copyOfRange(0, 10), 10) }
        val proxy = VideoCacheProxy(upstreamServing(cachedContent), store)
        val video = proxy.proxyUrl(urls[0])!!

        proxy.dropCached(proxy.playlistWithAudio(video, listOf(Track(urls[1], "Audio")))!!)

        assertEquals(listOf(false, false), stored.map { it.hasBlock(0, 10) })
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
        private const val MEGABYTE = 1024 * 1024
        private const val PLAYLIST = "#EXTM3U\n#EXTINF:10,\nseg-1.ts\n#EXT-X-ENDLIST\n"
        private val VIDEO = "video/mp4".toMediaType()
        private val HLS = "application/vnd.apple.mpegurl".toMediaType()
    }
}
