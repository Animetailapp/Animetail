package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.data.debrid.DebridNoticeException
import eu.kanade.tachiyomi.data.debrid.debridNotice
import eu.kanade.tachiyomi.ui.player.cache.RememberedRedirects
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import okhttp3.Dns
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import tachiyomi.core.common.util.system.logcat
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Serves a download's network inputs to FFmpeg from 127.0.0.1, fetching them with OkHttp.
 *
 * FFmpeg's HLS demuxer doesn't reconnect segment requests (it doesn't pass `reconnect` on to them),
 * so a connection that drops or stalls in the middle of a segment loses the rest of that segment and
 * the downloaded episode skips. The relay resumes a cut response with a Range request from where it
 * stopped, so FFmpeg only ever reads complete responses. HLS playlists are rewritten so that their
 * segments, keys, init sections and renditions are fetched through the relay too.
 *
 * With [readAhead] on, the relay also downloads ahead in parallel: the next HLS segments
 * ([HlsSegmentReadAhead]) and the next byte ranges of a plain video file ([ParallelRangeStream]).
 *
 * With [parts], the segments and ranges it fetched are kept until the download finishes, and an
 * attempt that starts over reads them from there.
 *
 * When a response can't be completed or the host refuses it, [failure] is set and FFmpeg sees an
 * error. The download has to fail then, since FFmpeg would otherwise skip the segment and still
 * write the file.
 */
class DownloadStreamRelay internal constructor(
    client: OkHttpClient,
    headers: Headers,
    private val parts: DownloadPartStore? = null,
    private val busyHostDelaysMillis: List<Long> = BUSY_HOST_DELAYS_MILLIS,
) : NanoHTTPD(LOOPBACK, 0) {

    // Sources often copy browser headers. OkHttp only decompresses responses itself when the request
    // has no Accept-Encoding, a fixed Host breaks segments served from another domain, and the relay
    // sets Range itself.
    private val headers = headers.newBuilder()
        .removeAll("Accept-Encoding")
        .removeAll("Host")
        .removeAll("Range")
        .build()

    private val client = client.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .cache(null)
        .addInterceptor(RememberedRedirects())
        .build()

    // Videos an extension serves from the device itself (a local HLS proxy). A DNS-over-HTTPS
    // client won't look up "localhost", and such a server often fetches and decrypts a whole
    // segment before it answers, so it gets no read timeout: the download's stall timeout still
    // stops a server that hangs.
    private val loopbackClient = this.client.newBuilder()
        .dns(LOOPBACK_DNS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    // HTTP/2 would send every range over one connection, and slow hosts limit each connection.
    private val rangeClient = this.client.newBuilder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .build()

    private val connectionsByHost = ConcurrentHashMap<String, HostConnections>()

    private val readAheadExecutor: ExecutorService = Executors.newFixedThreadPool(READ_AHEAD_THREADS) { task ->
        Thread(task, "DownloadReadAhead").apply { isDaemon = true }
    }
    private val segmentReadAhead = HlsSegmentReadAhead(readAheadExecutor, SEGMENTS_AHEAD, ::fetchSegment)
    private val partKeys = HlsPartKeys()

    /**
     * Whether responses are downloaded ahead in parallel. Off while the source is probed: ffprobe
     * opens every variant of a master playlist, most of which aren't downloaded.
     */
    @Volatile
    var readAhead = false

    private val nextId = AtomicInteger()
    private val urlById = ConcurrentHashMap<String, HttpUrl>()
    private val idByUrl = ConcurrentHashMap<HttpUrl, String>()

    private val _failure = AtomicReference<StreamRelayException?>()

    /** The first response the relay gave up on, if any. */
    val failure: StreamRelayException? get() = _failure.get()

    /** Called on the first response the relay gives up on, e.g. to stop FFmpeg right away. */
    @Volatile
    var onFailure: ((StreamRelayException) -> Unit)? = null

    /**
     * Forgets earlier failures. ffprobe opens the variants of a master playlist that FFmpeg may not
     * download, so a failure while probing must not fail the download.
     */
    fun clearFailure() {
        _failure.set(null)
    }

    fun open(): DownloadStreamRelay = apply { start(SOCKET_READ_TIMEOUT, true) }

    override fun stop() {
        segmentReadAhead.clear()
        readAheadExecutor.shutdownNow()
        super.stop()
    }

    /** Returns the relay URL FFmpeg should read [url] from, or [url] itself if it isn't fetched over the network. */
    fun relayUrl(url: String): String {
        val input = url.toHttpUrlOrNull() ?: return url
        partKeys.addInput(input)
        return relayUrl(input)
    }

    private fun relayUrl(url: HttpUrl): String {
        val id = idByUrl.getOrPut(url) {
            nextId.incrementAndGet().toString().also { urlById[it] = url }
        }
        // Keep the last path segment: FFmpeg picks demuxers and checks segment extensions by name.
        val name = url.pathSegments.lastOrNull { it.isNotEmpty() } ?: "stream"
        return HttpUrl.Builder()
            .scheme("http")
            .host(LOOPBACK)
            .port(listeningPort)
            .addPathSegment(id)
            .addPathSegment(name)
            .build()
            .toString()
    }

    override fun serve(session: IHTTPSession): Response {
        val id = session.uri.trimStart('/').substringBefore('/')
        val url = urlById[id] ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "")
        return try {
            relay(url, session.headers["range"])
        } catch (e: IOException) {
            fail(url, e)
            newFixedLengthResponse(status(502, "Bad Gateway"), MIME_PLAINTEXT, "")
        }
    }

    private fun relay(url: HttpUrl, range: String?): Response {
        // FFmpeg asks for "bytes=0-" even when it reads a whole response
        val readsWhole = range == null || range == "bytes=0-"
        if (readsWhole) {
            val segment = if (readAhead) segmentReadAhead.take(url) else null
            (segment ?: keptSegment(url))?.let {
                return newFixedLengthResponse(
                    Response.Status.OK,
                    "application/octet-stream",
                    ByteArrayInputStream(it),
                    it.size.toLong(),
                )
            }
        }

        val upstream = fetchWhenAccepted(url, range)
        val code = upstream.code
        if (code != 200 && code != 206) {
            upstream.close()
            // FFmpeg skips an HLS segment it can't fetch and still writes the file. 416 is a range
            // past the end, which FFmpeg asks for when it reads to the end of a file.
            if (code != 416) fail(url, IOException("HTTP $code"), busyHost = upstream.busyHost())
            return newFixedLengthResponse(status(code, upstream.message), MIME_PLAINTEXT, "")
        }

        if (isPlaylist(upstream)) {
            val text = upstream.use { it.body.string() }
            val entries = mutableListOf<HttpUrl>()
            // Byte-range segments are read with Range requests, which aren't downloaded ahead
            if ("#EXTINF" in text && "#EXT-X-BYTERANGE" !in text) {
                segmentReadAhead.addPlaylist(mediaSegments(text, upstream.request.url))
            }
            val rewritten = rewritePlaylist(text, upstream.request.url) { entry ->
                entries += entry
                relayUrl(entry)
            }
            partKeys.addPlaylist(url, text, entries)
            return newFixedLengthResponse(Response.Status.OK, HLS_MIME, rewritten)
        }

        val length = upstream.body.contentLength()
        val downloadsAhead = readAhead && length >= MIN_PARALLEL_BYTES && url.host !in LOOPBACK_HOSTS
        val body = if (downloadsAhead && (code == 206 || servesRanges(url, upstream))) {
            val start = startOffset(upstream, range)
            upstream.close()
            val connections = connectionsTo(url)
            val end = start + length
            val fileSize = upstream.header("Content-Range")?.substringAfter('/')?.toLongOrNull() ?: end
            ParallelRangeStream(start, end, RANGE_CHUNK_BYTES, connections::limit, readAheadExecutor) { from, to ->
                // The size identifies the file: its link is often another one in the next attempt
                val partKey = "$fileSize|$from-$to"
                parts?.find(partKey)?.readBytes()
                    ?: fetchRange(url, from, to, connections).also { parts?.save(partKey, it) }
            }
        } else {
            val body = ResumingInputStream(url, upstream, range)
            val partKey = partKeys[url].takeIf { readsWhole && length in 1..MAX_SEGMENT_BYTES }
            if (parts != null && partKey != null) {
                KeepingInputStream(body, length) { parts.save(partKey, it) }
            } else {
                body
            }
        }
        val response = if (length >= 0) {
            newFixedLengthResponse(status(code, upstream.message), upstream.mime(), body, length)
        } else {
            newChunkedResponse(status(code, upstream.message), upstream.mime(), body)
        }
        upstream.header("Content-Range")?.let { response.addHeader("Content-Range", it) }
        upstream.header("Accept-Ranges")?.let { response.addHeader("Accept-Ranges", it) }
        return response
    }

    /**
     * The size in bytes of the file at [url], or null when the host doesn't tell or can't send a part
     * of it, as [openFile] needs.
     */
    fun fileSize(url: String): Long? {
        return fetchWhenAccepted(url.toHttpUrl(), "bytes=0-0").use { response ->
            response.header("Content-Range")?.substringAfter('/')?.toLongOrNull()?.takeIf { response.code == 206 }
        }
    }

    /**
     * Reads the file at [url], of [size] bytes, from the byte [start] on. It is for a file that is saved
     * as it comes instead of going through FFmpeg, so its ranges aren't kept in [parts].
     */
    fun openFile(url: String, start: Long, size: Long): InputStream {
        val httpUrl = url.toHttpUrl()
        if (readAhead && size - start >= MIN_PARALLEL_BYTES && httpUrl.host !in LOOPBACK_HOSTS) {
            val connections = connectionsTo(httpUrl)
            return ParallelRangeStream(start, size, RANGE_CHUNK_BYTES, connections::limit, readAheadExecutor) {
                    from,
                    to,
                ->
                fetchRange(httpUrl, from, to, connections)
            }
        }
        val range = "bytes=$start-${size - 1}"
        val response = fetchWhenAccepted(httpUrl, range)
        val responseStart = response.header("Content-Range")?.let(::contentRangeStart)
        if (response.code != 206 || responseStart != start) {
            response.close()
            val error = IOException("Host didn't send $range (HTTP ${response.code}, starts at $responseStart)")
            fail(httpUrl, error, busyHost = response.busyHost())
            throw error
        }
        return ResumingInputStream(httpUrl, response, range)
    }

    private fun connectionsTo(url: HttpUrl): HostConnections =
        connectionsByHost.computeIfAbsent(url.host) { HostConnections(PARALLEL_RANGES) }

    /**
     * Requests [url], retrying network errors and server errors.
     *
     * @throws DebridNoticeException if a debrid service answers with a notice instead of the video.
     */
    private fun fetch(url: HttpUrl, range: String?, client: OkHttpClient = clientFor(url)): okhttp3.Response {
        val request = Request.Builder()
            .url(url)
            .headers(headers)
            .apply { range?.let { header("Range", it) } }
            .build()
        var lastError: IOException? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) Thread.sleep(retryDelayMillis(attempt))
            try {
                val response = client.newCall(request).execute()
                response.debridNotice()?.let { notice ->
                    response.close()
                    throw DebridNoticeException(notice)
                }
                if (response.code < 500 || attempt == MAX_ATTEMPTS - 1) return response
                response.close()
                lastError = IOException("HTTP ${response.code}")
            } catch (e: DebridNoticeException) {
                throw e
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError!!
    }

    /**
     * Like [fetch], but waits for a host that gets too many requests. Debrid links answer again after some
     * seconds, and every other video of the episode is on the same host.
     */
    private fun fetchWhenAccepted(url: HttpUrl, range: String?): okhttp3.Response {
        for (delayMillis in busyHostDelaysMillis) {
            val response = fetch(url, range)
            if (response.code != TOO_MANY_REQUESTS) return response
            response.close()
            logcat(LogPriority.INFO) { "${response.request.url.host} gets too many requests, waiting $delayMillis ms" }
            Thread.sleep(delayMillis)
            if (!isAlive) throw IOException("The download was stopped")
        }
        return fetch(url, range)
    }

    /** The HLS segment [url] if this or an earlier attempt already downloaded it. */
    private fun keptSegment(url: HttpUrl): ByteArray? = partKeys[url]?.let { parts?.find(it) }?.readBytes()

    /** Downloads a whole HLS segment ahead. A failure isn't reported: FFmpeg's own request retries it. */
    private fun fetchSegment(url: HttpUrl): ByteArray {
        keptSegment(url)?.let { return it }
        val response = fetchWhenAccepted(url, null)
        if (response.code != 200 && response.code != 206) {
            response.close()
            throw IOException("HTTP ${response.code}")
        }
        // Without a length, a cut segment can't be told from a complete one
        val hasLength = response.body.contentLength() >= 0
        val segment = ResumingInputStream(url, response, null, reportsFailure = false).use { it.readBytes() }
        if (hasLength) partKeys[url]?.let { parts?.save(it, segment) }
        return segment
    }

    /**
     * Fetches a range, opening only as many connections as the host accepted from then on when it refuses one. A
     * host that refuses the same range again counts them in another way, so it gets just a few.
     */
    private fun fetchRange(url: HttpUrl, from: Long, to: Long, connections: HostConnections): ByteArray {
        var refusals = 0
        while (true) {
            var delayMillis = 0L
            connections.withConnection {
                val response = openRange(url, "bytes=$from-$to")
                val refusalDelay = refusalDelayMillis(response.code, refusals + 1)
                if (refusalDelay == null) {
                    readRange(url, response, from, to)
                } else {
                    response.close()
                    connections.reduceToAccepted(CAUTIOUS_PARALLEL_RANGES)
                    delayMillis = refusalDelay
                    null
                }
            }?.let { return it }
            refusals++
            if (refusals > 1) connections.reduceTo(CAUTIOUS_PARALLEL_RANGES)
            Thread.sleep(delayMillis)
        }
    }

    /**
     * How long to wait before asking again for a range refused [refusals] times, the last one with [code]. Null when
     * it wasn't refused, or too many times already.
     */
    private fun refusalDelayMillis(code: Int, refusals: Int): Long? = when {
        code !in TOO_MANY_CONNECTIONS_CODES -> null

        // The first 429 may only be about the connections open at the same time, which are fewer in the next try
        code == TOO_MANY_REQUESTS && refusals > 1 -> busyHostDelaysMillis.getOrNull(refusals - 2)

        refusals < MAX_ATTEMPTS -> retryDelayMillis(refusals)

        else -> null
    }

    private fun openRange(url: HttpUrl, range: String): okhttp3.Response = try {
        fetch(url, range, rangeClient)
    } catch (e: IOException) {
        // Interrupted when FFmpeg reads another part of the file: nobody waits for this one
        if (!Thread.currentThread().isInterrupted) fail(url, e)
        throw e
    }

    private fun readRange(url: HttpUrl, response: okhttp3.Response, from: Long, to: Long): ByteArray {
        val range = "bytes=$from-$to"
        val start = response.header("Content-Range")?.let(::contentRangeStart)
        if (response.code != 206 || start != from) {
            response.close()
            val error = IOException("Host didn't send $range (HTTP ${response.code}, starts at $start)")
            fail(url, error, busyHost = response.busyHost())
            throw error
        }
        val bytes = ResumingInputStream(url, response, range).use { it.readBytes() }
        if (bytes.size.toLong() != to - from + 1) {
            val error = IOException("Host sent ${bytes.size} bytes of $range")
            fail(url, error)
            throw error
        }
        return bytes
    }

    /** OK.ru answers 200 to a range that covers the whole file, so [response] alone doesn't tell. */
    private fun servesRanges(url: HttpUrl, response: okhttp3.Response): Boolean =
        response.header("Accept-Ranges") == "bytes" && fetchWhenAccepted(url, "bytes=0-0").use { it.code == 206 }

    internal fun clientFor(url: HttpUrl): OkHttpClient = if (url.host in LOOPBACK_HOSTS) loopbackClient else client

    private fun fail(url: HttpUrl, e: IOException, busyHost: String? = null) {
        val failure = StreamRelayException("Couldn't fetch ${url.host}: ${e.message}", e, busyHost)
        if (_failure.compareAndSet(null, failure)) {
            logcat(LogPriority.WARN, e) { "Download relay gave up on ${url.redacted()}" }
            onFailure?.invoke(failure)
        }
    }

    /**
     * The body of a media response. When the connection fails before the body is complete, the rest
     * is requested with a Range request from the first missing byte, so the reader never sees the gap.
     */
    private inner class ResumingInputStream(
        private val url: HttpUrl,
        first: okhttp3.Response,
        requestedRange: String?,
        private val reportsFailure: Boolean = true,
    ) : InputStream() {

        private var current: okhttp3.Response = first
        private var input: InputStream = first.body.byteStream()

        // Absolute offsets in the resource of the next byte to read and of the end (exclusive),
        // when known.
        private var position: Long = startOffset(first, requestedRange)
        private val end: Long? = endOffset(first, position)

        private var resumes = 0

        override fun read(): Int {
            val buffer = ByteArray(1)
            return if (read(buffer, 0, 1) == -1) -1 else buffer[0].toInt() and 0xff
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            while (true) {
                val error = try {
                    val n = input.read(b, off, len)
                    if (n > 0) {
                        position += n
                        return n
                    }
                    if (end == null || position >= end) return -1
                    IOException("Stream ended at $position of $end")
                } catch (e: IOException) {
                    e
                }
                resume(error)
            }
        }

        private fun resume(cause: IOException) {
            current.close()
            // Interrupted when the relay stops, e.g. a cancelled read ahead: nothing to resume
            if (Thread.currentThread().isInterrupted) throw cause
            if (end == null || resumes >= MAX_RESUMES || cause is DebridNoticeException) {
                if (reportsFailure) fail(url, cause)
                throw cause
            }
            resumes++
            logcat(LogPriority.INFO) {
                "Download relay resuming ${url.redacted()} at $position of $end (${cause.message})"
            }
            Thread.sleep(retryDelayMillis(resumes))
            val response = try {
                fetchWhenAccepted(url, "bytes=$position-${end - 1}")
            } catch (e: IOException) {
                resume(e)
                return
            }
            val start = response.header("Content-Range")?.let(::contentRangeStart)
            if (response.code != 206 || start != position) {
                response.close()
                val error = IOException("Host didn't resume at $position (HTTP ${response.code}, starts at $start)")
                if (reportsFailure) fail(url, error, busyHost = response.busyHost())
                throw error
            }
            current = response
            input = response.body.byteStream()
        }

        override fun close() {
            current.close()
        }
    }

    /** Hands the whole response of [length] bytes to [keep] once it was read to the end. */
    private class KeepingInputStream(
        private val body: InputStream,
        private val length: Long,
        private val keep: (ByteArray) -> Unit,
    ) : InputStream() {

        private val received = ByteArrayOutputStream()

        override fun read(): Int {
            val buffer = ByteArray(1)
            return if (read(buffer, 0, 1) == -1) -1 else buffer[0].toInt() and 0xff
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = body.read(b, off, len)
            if (n > 0) {
                received.write(b, off, n)
                if (received.size().toLong() == length) keep(received.toByteArray())
            }
            return n
        }

        override fun close() = body.close()
    }

    companion object {
        private const val LOOPBACK = "127.0.0.1"
        private const val HLS_MIME = "application/vnd.apple.mpegurl"
        private val LOOPBACK_HOSTS = setOf(LOOPBACK, "localhost", "[::1]", "::1")

        internal val LOOPBACK_DNS = Dns { host ->
            if (host.equals("localhost", ignoreCase = true)) {
                listOf(InetAddress.getByAddress("localhost", byteArrayOf(127, 0, 0, 1)))
            } else {
                Dns.SYSTEM.lookup(host)
            }
        }

        private const val CONNECT_TIMEOUT_SECONDS = 15L

        // A host that sends nothing for this long is treated as a dropped connection and resumed.
        private const val READ_TIMEOUT_SECONDS = 20L

        // FFmpeg may pause reading while it writes; the relay waits as long as the download's
        // stall timeout instead of closing the connection on it.
        private const val SOCKET_READ_TIMEOUT = 3 * 60 * 1000

        // An HLS video can come with a dozen audio and subtitle playlists, all read ahead at the same time
        private const val READ_AHEAD_THREADS = 16
        private const val SEGMENTS_AHEAD = 4
        private const val PARALLEL_RANGES = 16
        private const val CAUTIOUS_PARALLEL_RANGES = 4
        private const val RANGE_CHUNK_BYTES = 1024L * 1024
        private const val TOO_MANY_REQUESTS = 429
        private val TOO_MANY_CONNECTIONS_CODES = setOf(403, TOO_MANY_REQUESTS)
        private val BUSY_HOST_DELAYS_MILLIS = listOf(5_000L, 10_000L, 20_000L)

        // Smaller responses, such as the index at the end of an MP4, aren't worth splitting
        private const val MIN_PARALLEL_BYTES = 8 * RANGE_CHUNK_BYTES

        // Held in memory until it is complete; anything longer isn't a segment
        private const val MAX_SEGMENT_BYTES = 64L * 1024 * 1024

        private const val MAX_ATTEMPTS = 4
        private const val MAX_RESUMES = 8

        private fun retryDelayMillis(attempt: Int) = 1000L shl (attempt - 1).coerceAtMost(4)

        private val URI_ATTRIBUTE = Regex("""URI="([^"]*)"""")

        private fun isPlaylist(response: okhttp3.Response): Boolean {
            val head = response.peekBody(PLAYLIST_PEEK_BYTES).string().removePrefix("\uFEFF").trimStart()
            return head.startsWith("#EXTM3U")
        }

        private const val PLAYLIST_PEEK_BYTES = 64L

        /**
         * Rewrites every URI in the HLS playlist [text] (segments, variant playlists, and the `URI`
         * attributes of tags such as `#EXT-X-KEY`, `#EXT-X-MAP` and `#EXT-X-MEDIA`) to [relay] of the
         * URI resolved against [base]. URIs that aren't http(s), such as `data:` keys, are kept.
         */
        internal fun rewritePlaylist(text: String, base: HttpUrl, relay: (HttpUrl) -> String): String {
            fun rewrite(uri: String): String = base.resolve(uri)?.let(relay) ?: uri
            return text.lineSequence().joinToString("\n") { line ->
                val trimmed = line.trim()
                when {
                    trimmed.isEmpty() -> line
                    trimmed.startsWith("#") -> URI_ATTRIBUTE.replace(line) { "URI=\"${rewrite(it.groupValues[1])}\"" }
                    else -> rewrite(trimmed)
                }
            }
        }

        /** The segment URIs of the media playlist [text], resolved against [base]. */
        internal fun mediaSegments(text: String, base: HttpUrl): List<HttpUrl> = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { base.resolve(it) }
            .toList()

        internal fun contentRangeStart(contentRange: String): Long? =
            contentRange.substringAfter("bytes ", "").substringBefore('-').trim().toLongOrNull()

        private fun startOffset(response: okhttp3.Response, requestedRange: String?): Long {
            if (response.code != 206) return 0
            return response.header("Content-Range")?.let(::contentRangeStart)
                ?: requestedRange?.substringAfter("bytes=")?.substringBefore('-')?.toLongOrNull()
                ?: 0
        }

        private fun endOffset(response: okhttp3.Response, start: Long): Long? {
            val length = response.body.contentLength()
            // Without a length, a cut can't be told apart from the end, so it can't be resumed.
            // A host that doesn't support ranges fails the resume, which is checked.
            return if (length < 0) null else start + length
        }

        /** The host that refused this request for getting too many: the link's, or the one it redirected to. */
        private fun okhttp3.Response.busyHost(): String? = request.url.host.takeIf { code == TOO_MANY_REQUESTS }

        private fun okhttp3.Response.mime() = header("Content-Type") ?: "application/octet-stream"

        private fun status(code: Int, message: String) = object : Response.IStatus {
            override fun getDescription() = "$code $message"
            override fun getRequestStatus() = code
        }

        // Debrid links carry the user's API key in the path, and logs are shared to report problems
        private fun HttpUrl.redacted() = "$host/…/${pathSegments.last()}"
    }
}

/**
 * The relay couldn't fetch one of a video's responses from its host.
 *
 * @property busyHost the host that refused it for getting too many requests, when that is why.
 */
class StreamRelayException(
    message: String,
    cause: Throwable,
    val busyHost: String? = null,
) : IOException(message, cause)
