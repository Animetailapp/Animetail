package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.data.debrid.DebridNotice
import fi.iki.elonen.NanoHTTPD
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import okhttp3.Dns
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

/**
 * FFmpeg's HLS demuxer drops the rest of a segment whose connection is cut, so the downloaded
 * episode skips. FFmpeg reads through the relay, which must hand it complete segments, or record a
 * failure so the download fails instead of saving a video with a gap.
 */
class DownloadStreamRelayTest {

    private val segment = Random(1).nextBytes(256 * 1024)
    private val host = FakeHost(segment)
    private val relay = DownloadStreamRelay(
        OkHttpClient(),
        Headers.headersOf(
            "Referer",
            "https://example.org/",
            "Accept-Encoding",
            "gzip, deflate, br",
            "Host",
            "playlist.example.org",
        ),
    )
    private val ffmpeg = OkHttpClient()

    @AfterEach
    fun afterEach() {
        relay.stop()
        host.stop()
    }

    private fun startAll() {
        host.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        relay.open()
    }

    private fun get(url: String) = ffmpeg.newCall(Request.Builder().url(relay.relayUrl(url)).build()).execute()

    @Test
    fun `a segment cut halfway is resumed from where it stopped`() {
        startAll()
        host.cutFirstResponse = true

        val body = get("${host.url}/seg005.ts").use { it.body.bytes() }

        body.contentEquals(segment) shouldBe true
        host.requests.map { it.range } shouldBe listOf(null, "bytes=${segment.size / 2}-${segment.size - 1}")
        host.requests.map { it.referer }.distinct() shouldBe listOf("https://example.org/")
        relay.failure.shouldBeNull()
    }

    @Test
    fun `a cut segment the host won't resume fails the download`() {
        startAll()
        host.cutFirstResponse = true
        host.ignoreRanges = true

        assertThrows<IOException> { get("${host.url}/seg005.ts").use { it.body.bytes() } }

        relay.failure.shouldNotBeNull()
    }

    @Test
    fun `browser headers that break relaying are not sent to the host`() {
        startAll()

        get("${host.url}/seg005.ts").use { it.body.bytes() }

        val request = host.requests.single()
        request.referer shouldBe "https://example.org/"
        // OkHttp's own value, so it decompresses the response itself
        request.acceptEncoding shouldBe "gzip"
        request.host shouldBe "127.0.0.1:${host.listeningPort}"
    }

    @Test
    fun `a failure can be forgotten, and the first failure after that is reported`() {
        startAll()
        var reported: StreamRelayException? = null
        relay.onFailure = { reported = it }

        // ffprobe opening a variant FFmpeg won't download
        get("${host.url}/missing.ts").use { it.code shouldBe 404 }
        reported.shouldNotBeNull()
        relay.clearFailure()
        relay.failure.shouldBeNull()

        reported = null
        get("${host.url}/missing.ts").use { it.code shouldBe 404 }
        reported.shouldNotBeNull()
        relay.failure shouldBe reported
    }

    @Test
    fun `a segment the host refuses fails the download`() {
        startAll()

        get("${host.url}/missing.ts").use { it.code shouldBe 404 }

        relay.failure.shouldNotBeNull()
    }

    @Test
    fun `playlists are rewritten so their segments come through the relay`() {
        startAll()

        val playlist = get("${host.url}/hls/index.m3u8").use { it.body.string() }
        val segmentUrl = playlist.lines().single { it.startsWith("http") }

        segmentUrl.toHttpUrl().host shouldBe "127.0.0.1"
        segmentUrl.toHttpUrl().pathSegments.last() shouldBe "seg005.ts"
        ffmpeg.newCall(Request.Builder().url(segmentUrl).build()).execute()
            .use { it.body.bytes() }.contentEquals(segment) shouldBe true
    }

    @Test
    fun `a playlist that starts with a byte order mark is still rewritten`() {
        startAll()

        val playlist = get("${host.url}/hls/bom.m3u8").use { it.body.string() }

        playlist.lines().single { it.startsWith("http") }.toHttpUrl().host shouldBe "127.0.0.1"
    }

    @Test
    fun `every URI of a playlist is rewritten, except ones that aren't http`() {
        val base = "https://cdn.example.org/show/ep1/index.m3u8".toHttpUrl()
        val playlist = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="key.bin",IV=0x1
            #EXT-X-MAP:URI="/init.mp4"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="a",URI="https://audio.example.org/ja.m3u8"
            #EXT-X-SESSION-KEY:METHOD=AES-128,URI="data:text/plain;base64,AAAA"
            #EXTINF:6.0,
            seg000.ts?token=abc

        """.trimIndent()

        DownloadStreamRelay.rewritePlaylist(playlist, base) {
            "relay:$it"
        } shouldBe """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="relay:https://cdn.example.org/show/ep1/key.bin",IV=0x1
            #EXT-X-MAP:URI="relay:https://cdn.example.org/init.mp4"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="a",URI="relay:https://audio.example.org/ja.m3u8"
            #EXT-X-SESSION-KEY:METHOD=AES-128,URI="data:text/plain;base64,AAAA"
            #EXTINF:6.0,
            relay:https://cdn.example.org/show/ep1/seg000.ts?token=abc

        """.trimIndent()
    }

    @Test
    fun `a server on the device is reached by name even when the source's DNS refuses localhost`() {
        // DNS-over-HTTPS doesn't resolve private hosts like localhost.
        val dohLike = Dns { throw UnknownHostException("private hosts not resolved: $it") }
        val localRelay = DownloadStreamRelay(OkHttpClient.Builder().dns(dohLike).build(), Headers.headersOf())
        host.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        localRelay.open()
        try {
            val url = relayGet(localRelay, "http://localhost:${host.listeningPort}/seg005.ts")

            url.contentEquals(segment) shouldBe true
            localRelay.failure.shouldBeNull()
        } finally {
            localRelay.stop()
        }
    }

    @Test
    fun `a server on the device gets no read timeout, other hosts keep theirs`() {
        relay.clientFor("http://localhost:8080/m3u8?url=x".toHttpUrl()).readTimeoutMillis shouldBe 0
        relay.clientFor("http://127.0.0.1:8080/m3u8".toHttpUrl()).readTimeoutMillis shouldBe 0
        relay.clientFor("http://[::1]:8080/m3u8".toHttpUrl()).readTimeoutMillis shouldBe 0
        relay.clientFor("https://cdn.example.org/seg.ts".toHttpUrl()).readTimeoutMillis shouldBe 20_000
    }

    private fun relayGet(relay: DownloadStreamRelay, url: String) =
        ffmpeg.newCall(Request.Builder().url(relay.relayUrl(url)).build()).execute().use { it.body.bytes() }

    @Test
    fun `a file is downloaded over fewer connections when the host refuses many`() {
        val fileHost = downloadFrom(LimitedHost(Random(2).nextBytes(24 * 1024 * 1024), maxConnections = 4))

        // Only some of the first 16 requests, sent before the host refused any, go over its limit
        (fileHost.refused.get() in 1..12) shouldBe true
    }

    @Test
    fun `a file is downloaded over as many connections as the host accepts`() {
        val fileHost = downloadFrom(LimitedHost(Random(4).nextBytes(48 * 1024 * 1024), maxConnections = 10))

        (fileHost.refused.get() in 1..12) shouldBe true
        // The first 16 requests alone reach the host's limit, so only the later ones tell
        fileHost.mostActiveAfterRefusal.get() shouldBeGreaterThan 6
    }

    @Test
    fun `a host that answers a whole file with 200 is still read in parts`() {
        val file = Random(3).nextBytes(24 * 1024 * 1024)
        val fileHost =
            downloadFrom(LimitedHost(file, maxConnections = 16, wholeFileStatus = NanoHTTPD.Response.Status.OK))

        (fileHost.parts.get() >= 24) shouldBe true
    }

    @Test
    fun `an attempt that starts over doesn't fetch the ranges it already has`(@TempDir dir: File) {
        val file = Random(4).nextBytes(24 * 1024 * 1024 + 123)

        downloadFrom(LimitedHost(file, maxConnections = 16), DownloadPartStore(dir, "MP4 1080p") { Long.MAX_VALUE })
        val again =
            downloadFrom(LimitedHost(file, maxConnections = 16), DownloadPartStore(dir, "MP4 1080p") { Long.MAX_VALUE })

        again.parts.get() shouldBe 0
    }

    @Test
    fun `an attempt that starts over doesn't fetch the segments it already has`(@TempDir dir: File) {
        host.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)

        repeat(2) {
            val store = DownloadPartStore(dir, "HLS 1080p") { Long.MAX_VALUE }
            val attempt = DownloadStreamRelay(OkHttpClient(), Headers.headersOf(), store).open()
            try {
                val playlist = relayGet(attempt, "${host.url}/hls/index.m3u8").decodeToString()
                val segmentUrl = playlist.lines().single { it.startsWith("http") }
                ffmpeg.newCall(Request.Builder().url(segmentUrl).build()).execute()
                    .use { it.body.bytes() }.contentEquals(segment) shouldBe true
            } finally {
                attempt.stop()
            }
        }

        host.requests.size shouldBe 1
    }

    @Test
    fun `a file saved directly goes on from where it stopped`(@TempDir dir: File) {
        val fileHost = LimitedHost(Random(5).nextBytes(24 * 1024 * 1024 + 123), maxConnections = 16)
        val half = 12 * 1024 * 1024 + 7
        val target = File(dir, "video").apply { writeBytes(fileHost.file.copyOf(half)) }
        fileHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        val client = OkHttpClient.Builder().dns { listOf(InetAddress.getByName("127.0.0.1")) }.build()
        val fileRelay = DownloadStreamRelay(client, Headers.headersOf()).open()
        fileRelay.readAhead = true
        val url = "http://cdn.example:${fileHost.listeningPort}/video.mp4"
        val reports = mutableListOf<Long>()

        try {
            val size = fileRelay.fileSize(url)!!
            size shouldBe fileHost.file.size.toLong()
            fileHost.parts.set(0)
            fileRelay.downloadFile(url, size, target) { reports += it }
        } finally {
            fileRelay.stop()
            fileHost.stop()
        }

        target.readBytes().contentEquals(fileHost.file) shouldBe true
        (fileHost.parts.get() in 12..13) shouldBe true
        reports.first() shouldBe half.toLong()
    }

    @Test
    fun `a host that can't send part of a file has no size to save it directly`() {
        host.ignoreRanges = true
        startAll()

        relay.fileSize("${host.url}/seg005.ts").shouldBeNull()
    }

    @Test
    fun `a link that redirects is resolved once for all the parts of its file`() {
        val file = Random(6).nextBytes(24 * 1024 * 1024)
        val fileHost = LimitedHost(file, maxConnections = 16)
        fileHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        val resolver = Resolver { "http://cdn.example:${fileHost.listeningPort}/video.mkv" }

        try {
            downloadResolved(resolver) { it.contentEquals(file) shouldBe true }.shouldBeNull()
        } finally {
            fileHost.stop()
        }

        resolver.requests.get() shouldBe 1
    }

    @Test
    fun `a debrid notice fails the download without asking again or showing the link`() {
        val resolver = Resolver { "http://debrid.example:$it/videos/failed_access_v3.mp4" }

        val failure = downloadResolved(resolver) {}

        failure.shouldNotBeNull().debridNotice shouldBe DebridNotice.ACCESS_DENIED
        failure.message.orEmpty().contains("secret-key") shouldBe false
        resolver.requests.get() shouldBe 1
    }

    @Test
    fun `a host that gets too many requests is waited for`() {
        val file = Random(7).nextBytes(1024)
        val fileHost = LimitedHost(file, maxConnections = 16)
        fileHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        val resolver = Resolver(refusals = 2) { "http://cdn.example:${fileHost.listeningPort}/video.mkv" }

        try {
            downloadResolved(resolver) { it.contentEquals(file) shouldBe true }.shouldBeNull()
        } finally {
            fileHost.stop()
        }

        resolver.requests.get() shouldBe 3
    }

    @Test
    fun `a host that keeps refusing is told apart from a broken video`() {
        val resolver = Resolver(refusals = Int.MAX_VALUE) { "" }

        downloadResolved(resolver) {}.shouldNotBeNull().busyHost shouldBe "debrid.example"

        resolver.requests.get() shouldBe 4
    }

    @Test
    fun `a host that gets too many requests is waited for while its ranges are read in parallel`() {
        val fileHost = LimitedHost(Random(8).nextBytes(24 * 1024 * 1024), maxConnections = 16, refusalsPerRange = 4)

        downloadFrom(fileHost, busyHostDelaysMillis = listOf(1, 1, 1))

        // One short retry and the three waits
        fileHost.requestsByRange.values.distinct() shouldBe listOf(5)
    }

    @Test
    fun `a host that keeps refusing the ranges is told apart from a broken video`() {
        val fileHost = LimitedHost(Random(9).nextBytes(24 * 1024 * 1024), 16, refusalsPerRange = Int.MAX_VALUE)
        fileHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        val client = OkHttpClient.Builder().dns { listOf(InetAddress.getByName("127.0.0.1")) }.build()
        val fileRelay =
            DownloadStreamRelay(client, Headers.headersOf(), busyHostDelaysMillis = listOf(1, 1, 1)).open()
        fileRelay.readAhead = true

        try {
            assertThrows<IOException> { relayGet(fileRelay, "http://cdn.example:${fileHost.listeningPort}/video.mp4") }
            fileRelay.failure.shouldNotBeNull().busyHost shouldBe "cdn.example"
        } finally {
            fileRelay.stop()
            fileHost.stop()
        }
    }

    @Test
    fun `a host that gets too many requests is waited for while segments are downloaded ahead`() {
        val segmentHost = BusySegmentHost(segment, refusals = 3)
        segmentHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        val fileRelay =
            DownloadStreamRelay(OkHttpClient(), Headers.headersOf(), busyHostDelaysMillis = listOf(1, 1, 1)).open()
        fileRelay.readAhead = true

        try {
            val playlist = relayGet(fileRelay, "http://127.0.0.1:${segmentHost.listeningPort}/index.m3u8")
            val segmentUrls = playlist.decodeToString().lines().filter { it.startsWith("http") }
            segmentUrls.forEach { url ->
                ffmpeg.newCall(Request.Builder().url(url).build()).execute()
                    .use { it.body.bytes() }.contentEquals(segment) shouldBe true
            }
            fileRelay.failure.shouldBeNull()
        } finally {
            fileRelay.stop()
            segmentHost.stop()
        }

        // The refused read ahead got the segment itself, so FFmpeg's request didn't ask for it again
        segmentHost.aheadRequests.get() shouldBe 4
    }

    /** Reads the video of [resolver] through a relay, and returns why the relay gave up, if it did. */
    private fun downloadResolved(resolver: Resolver, onRead: (ByteArray) -> Unit): StreamRelayException? {
        resolver.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        val client = OkHttpClient.Builder().dns { listOf(InetAddress.getByName("127.0.0.1")) }.build()
        val fileRelay =
            DownloadStreamRelay(client, Headers.headersOf(), busyHostDelaysMillis = listOf(1, 1, 1)).open()
        fileRelay.readAhead = true
        try {
            val link = "http://debrid.example:${resolver.listeningPort}/resolve/realdebrid/secret-key/hash/null/0/a.mkv"
            val request = Request.Builder().url(fileRelay.relayUrl(link)).header("Range", "bytes=0-").build()
            onRead(ffmpeg.newCall(request).execute().use { it.body.bytes() })
            return fileRelay.failure
        } finally {
            fileRelay.stop()
            resolver.stop()
        }
    }

    /**
     * Redirects every debrid link to [target], given its own port, after refusing the first [refusals] requests, and
     * serves the notices as short videos.
     */
    private class Resolver(
        private val refusals: Int = 0,
        private val target: (port: Int) -> String,
    ) : NanoHTTPD("127.0.0.1", 0) {
        val requests = AtomicInteger()

        override fun serve(session: IHTTPSession): Response {
            if (session.uri.startsWith("/videos/")) return newFixedLengthResponse("notice")
            if (requests.incrementAndGet() <= refusals) {
                return newFixedLengthResponse(Response.Status.TOO_MANY_REQUESTS, MIME_PLAINTEXT, "")
            }
            return newFixedLengthResponse(Response.Status.REDIRECT, MIME_PLAINTEXT, "")
                .apply { addHeader("Location", target(listeningPort)) }
        }
    }

    /** Serves a playlist of two segments, and answers 429 to the first [refusals] requests of the second one. */
    private class BusySegmentHost(private val segment: ByteArray, private val refusals: Int) :
        NanoHTTPD("127.0.0.1", 0) {
        val aheadRequests = AtomicInteger()

        override fun serve(session: IHTTPSession): Response {
            if (session.uri == "/index.m3u8") {
                val playlist = "#EXTM3U\n#EXTINF:6.0,\nseg0.ts\n#EXTINF:6.0,\nseg1.ts\n#EXT-X-ENDLIST\n"
                return newFixedLengthResponse(Response.Status.OK, "application/vnd.apple.mpegurl", playlist)
            }
            if (session.uri == "/seg1.ts" && aheadRequests.incrementAndGet() <= refusals) {
                return newFixedLengthResponse(Response.Status.TOO_MANY_REQUESTS, MIME_PLAINTEXT, "")
            }
            return newFixedLengthResponse(
                Response.Status.OK,
                "video/mp2t",
                segment.inputStream(),
                segment.size.toLong(),
            )
        }
    }

    private fun downloadFrom(
        fileHost: LimitedHost,
        store: DownloadPartStore? = null,
        busyHostDelaysMillis: List<Long> = listOf(1_000, 2_000, 4_000),
    ): LimitedHost {
        fileHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        val client = OkHttpClient.Builder().dns { listOf(InetAddress.getByName("127.0.0.1")) }.build()
        val fileRelay = DownloadStreamRelay(client, Headers.headersOf(), store, busyHostDelaysMillis).open()
        fileRelay.readAhead = true

        try {
            val request = Request.Builder()
                .url(fileRelay.relayUrl("http://cdn.example:${fileHost.listeningPort}/video.mp4"))
                .header("Range", "bytes=0-")
                .build()
            val body = ffmpeg.newCall(request).execute().use { it.body.bytes() }

            body.contentEquals(fileHost.file) shouldBe true
            fileRelay.failure.shouldBeNull()
        } finally {
            fileRelay.stop()
            fileHost.stop()
        }
        return fileHost
    }

    /**
     * Answers 429 to the requests over [maxConnections] at the same time, counting each until its body is sent, and to
     * the first [refusalsPerRange] of each range.
     */
    private class LimitedHost(
        val file: ByteArray,
        private val maxConnections: Int,
        private val wholeFileStatus: NanoHTTPD.Response.Status = NanoHTTPD.Response.Status.PARTIAL_CONTENT,
        private val refusalsPerRange: Int = 0,
    ) : NanoHTTPD("127.0.0.1", 0) {
        val requestsByRange = ConcurrentHashMap<String, Int>()
        val refused = AtomicInteger()
        val parts = AtomicInteger()
        val mostActiveAfterRefusal = AtomicInteger()
        private val active = AtomicInteger()

        override fun serve(session: IHTTPSession): Response {
            val (start, end) = (session.headers["range"] ?: "bytes=0-").substringAfter("bytes=").split('-')
            // The first request is open-ended, and closed once its size is known
            if (end.isEmpty()) return part(start.toInt(), file.size - 1, wholeFileStatus)
            if (requestsByRange.merge("$start-$end", 1, Int::plus)!! <= refusalsPerRange) {
                return newFixedLengthResponse(Response.Status.TOO_MANY_REQUESTS, MIME_PLAINTEXT, "")
            }
            if (active.incrementAndGet() > maxConnections) {
                active.decrementAndGet()
                refused.incrementAndGet()
                return newFixedLengthResponse(Response.Status.TOO_MANY_REQUESTS, MIME_PLAINTEXT, "")
            }
            // The first requests are sent before the relay knows of any refusal
            if (parts.incrementAndGet() > 2 * maxConnections) {
                mostActiveAfterRefusal.accumulateAndGet(active.get(), ::maxOf)
            }
            return part(start.toInt(), end.toInt()).apply {
                data = SlowBody(data, end.toInt() - start.toInt() + 1) { active.decrementAndGet() }
            }
        }

        /** Takes a while to send [length] bytes, and calls [onSent] as it gives the last one. */
        private class SlowBody(body: InputStream, length: Int, private val onSent: () -> Unit) :
            FilterInputStream(body) {
            private var left = length

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                Thread.sleep(1)
                val count = super.read(b, off, len)
                if (count > 0) {
                    left -= count
                    if (left == 0) onSent()
                }
                return count
            }
        }

        private fun part(
            start: Int,
            end: Int,
            status: Response.Status = Response.Status.PARTIAL_CONTENT,
        ): Response {
            val length = end - start + 1
            return newFixedLengthResponse(
                status,
                "video/mp4",
                file.inputStream(start, length),
                length.toLong(),
            ).apply {
                addHeader("Accept-Ranges", "bytes")
                if (status == Response.Status.PARTIAL_CONTENT) {
                    addHeader("Content-Range", "bytes $start-$end/${file.size}")
                }
            }
        }
    }

    private class FakeHost(private val segment: ByteArray) : NanoHTTPD("127.0.0.1", 0) {
        data class Received(val range: String?, val referer: String?, val acceptEncoding: String?, val host: String?)

        val requests: MutableList<Received> = Collections.synchronizedList(mutableListOf())

        @Volatile var cutFirstResponse = false

        @Volatile var ignoreRanges = false

        val url get() = "http://127.0.0.1:$listeningPort"

        override fun serve(session: IHTTPSession): Response {
            if (session.uri == "/hls/index.m3u8" || session.uri == "/hls/bom.m3u8") {
                val bom = if (session.uri == "/hls/bom.m3u8") "\uFEFF" else ""
                val playlist = "$bom#EXTM3U\n#EXTINF:6.0,\n../seg005.ts\n#EXT-X-ENDLIST\n".toByteArray()
                return newFixedLengthResponse(
                    Response.Status.OK,
                    "application/vnd.apple.mpegurl",
                    playlist.inputStream(),
                    playlist.size.toLong(),
                )
            }
            if (session.uri !=
                "/seg005.ts"
            ) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "")
            }

            val range = session.headers["range"]
            requests +=
                Received(range, session.headers["referer"], session.headers["accept-encoding"], session.headers["host"])
            val start =
                range?.takeUnless { ignoreRanges }?.substringAfter("bytes=")?.substringBefore('-')?.toLong() ?: 0L
            val bytes = segment.copyOfRange(start.toInt(), segment.size)
            val cut = cutFirstResponse && requests.size == 1
            val body: InputStream = if (cut) CutStream(bytes, segment.size / 2) else bytes.inputStream()

            val response = if (start > 0) {
                newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, "video/mp2t", body, bytes.size.toLong())
                    .apply { addHeader("Content-Range", "bytes $start-${segment.size - 1}/${segment.size}") }
            } else {
                newFixedLengthResponse(Response.Status.OK, "video/mp2t", body, bytes.size.toLong())
            }
            if (!ignoreRanges) response.addHeader("Accept-Ranges", "bytes")
            return response
        }
    }

    /** Sends the first [cutAt] bytes, then fails like a dropped connection. */
    private class CutStream(bytes: ByteArray, private val cutAt: Int) : InputStream() {
        private val input = bytes.inputStream()
        private var sent = 0

        override fun read(): Int = throw UnsupportedOperationException()

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (sent >= cutAt) throw IOException("connection dropped")
            val n = input.read(b, off, minOf(len, cutAt - sent))
            sent += n
            return n
        }
    }
}
