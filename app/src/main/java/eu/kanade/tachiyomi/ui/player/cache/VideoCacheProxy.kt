package eu.kanade.tachiyomi.ui.player.cache

import android.content.Context
import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.network.interceptor.UserAgentInterceptor
import eu.kanade.tachiyomi.ui.player.VideoDiskCache
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.encodeUtf8
import tachiyomi.core.common.util.system.logcat
import java.io.EOFException
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Local HTTP proxy between mpv and the video hosts that keeps the played bytes in a
 * [VideoCacheStore], so reopening an episode or seeking back to a watched part doesn't wait for
 * the network.
 *
 * mpv's request headers are forwarded unchanged, so hosts receive the same requests as when mpv
 * connects directly. HLS playlists are rewritten so their segments go through the proxy too.
 * Anything the proxy can't handle (no range support, unknown length) is passed through as is.
 */
class VideoCacheProxy(
    private val client: OkHttpClient,
    val store: VideoCacheStore,
    private val prefetchEnabled: () -> Boolean = { true },
    private val cachingEnabled: () -> Boolean = { true },
    private val retryFailedParts: () -> Boolean = { false },
    private val host: String = LOCALHOST,
    private val socketReadTimeoutMillis: Int = NanoHTTPD.SOCKET_READ_TIMEOUT,
    /** Headers added to every response a LAN proxy sends, by its MIME type, for receivers that need more than CORS. */
    private val responseHeaders: (mimeType: String) -> Map<String, String> = { emptyMap() },
    /** Whether the links of this proxy don't say where the video comes from, for giving them to other people. */
    private val hidesUrls: Boolean = false,
) {
    // Only URLs carrying this token are served, other apps can't use the proxy as a relay.
    private val token = UUID.randomUUID().toString().replace("-", "")
    private var server: Server? = null
    private val hiddenUrls = object : LinkedHashMap<String, HttpUrl>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, HttpUrl>) = size > MAX_RESOURCE_OWNERS
    }
    private val activeRequests = AtomicInteger()

    @Volatile
    private var lastActivityMs: Long = System.currentTimeMillis()

    @Volatile
    private var lastRefusalMs = 0L

    // External players can drop the headers a host requires (mp4upload answers 403 without its
    // Referer), so the ones given in proxyUrl are added to every request made to that host.
    // Variant playlists and segments are cached by URL; they're tagged with the video they were
    // listed for, so clearing an episode also clears them.
    private val resourceOwners = object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>) = size > MAX_RESOURCE_OWNERS
    }

    // Kept per URL, and passed on to the URLs a playlist lists, so headers given for one video never
    // reach other videos of the same host.
    private val requiredHeaders = object : LinkedHashMap<String, Headers>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Headers>) = size > MAX_RESOURCE_OWNERS
    }

    // Playlists made here, which no host serves, by the name they're served under.
    private val ownPlaylists = object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>) = size > MAX_OWN_PLAYLISTS
    }

    // HTTP/2 would send every part over one connection, and slow hosts limit each connection.
    private val partClient = client.newBuilder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectionPool(ConnectionPool(PART_THREADS, PART_THREAD_IDLE_SECONDS, TimeUnit.SECONDS))
        .build()
    private val slowHosts = ConcurrentHashMap.newKeySet<String>()
    private val latestRequests = ConcurrentHashMap<HttpUrl, VideoRequest>()
    private val partExecutor = ThreadPoolExecutor(
        PART_THREADS,
        PART_THREADS,
        PART_THREAD_IDLE_SECONDS,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(),
    ) { task -> Thread(task, "VideoCacheParts").apply { isDaemon = true } }.apply { allowCoreThreadTimeOut(true) }

    private val prefetcher = SegmentPrefetcher(
        client = client,
        download = { url, headers, calls, onResumable ->
            downloadToCache(url, headers, calls = calls, onResumable = onResumable)
        },
        isCached = { store.resource(it.storageKey()).isComplete() },
    )

    /**
     * Returns the URL mpv should open to play [url] through the proxy, or null when the proxy
     * couldn't be started and the video has to be played directly.
     *
     * @param cacheKey identifies the video when its URL changes between plays, see [cacheKey].
     */
    @Synchronized
    fun proxyUrl(url: String, cacheKey: String? = null, requiredHeaders: Headers? = null): String? {
        val httpUrl = url.toHttpUrlOrNull() ?: return null
        requiredHeaders?.let { registerRequiredHeaders(httpUrl, it) }
        val port = startedPort() ?: return null
        return proxyUrl(port, httpUrl, cacheKey)
    }

    /**
     * URL of a stream that plays [videoUrl], this proxy's URL of an HLS playlist without sound, with
     * [audioTracks], fetched with [requiredHeaders]. Null when none of them can be served. The same stream
     * always gets the same URL.
     */
    @Synchronized
    fun playlistWithAudio(videoUrl: String, audioTracks: List<Track>, requiredHeaders: Headers? = null): String? {
        val port = startedPort() ?: return null
        val renditions = audioTracks.mapNotNull { track ->
            proxyUrl(track.url, requiredHeaders = requiredHeaders)?.let { AudioRendition(track.lang, it) }
        }
        if (renditions.isEmpty()) return null
        val playlist = HlsPlaylist.withAudio(videoUrl, renditions)
        val name = playlist.encodeUtf8().sha256().hex()
        synchronized(ownPlaylists) { ownPlaylists[name] = playlist }
        return "http://$host:$port/$token/$OWN_PLAYLIST_PATH/$name/master.m3u8"
    }

    /** Deletes what is stored of the video served as [proxiedUrl], with everything its playlists list. */
    fun dropCached(proxiedUrl: String) {
        val segments = proxiedUrl.toHttpUrlOrNull()?.pathSegments ?: return
        if (segments.size < 3 || segments[0] != token) return
        if (segments[1] == OWN_PLAYLIST_PATH) {
            val playlist = synchronized(ownPlaylists) { ownPlaylists[segments[2]] } ?: return
            HlsPlaylist.listedUrls(playlist, proxiedUrl.toHttpUrl()).forEach { dropCached(it.toString()) }
            return
        }
        val url = segments[1].decodeBase64()?.utf8()?.toHttpUrlOrNull() ?: return
        val cacheKey = segments[2].takeIf { it != NO_CACHE_KEY }?.decodeBase64()?.utf8()
        dropCached(store.resource(cacheKey ?: url.storageKey()))
    }

    private fun dropCached(resource: VideoCacheStore.Resource) {
        val playlist = resource.readPlaylist()
        resource.delete()
        val baseUrl = playlist?.url?.toHttpUrlOrNull() ?: return
        HlsPlaylist.listedUrls(playlist.body, baseUrl).forEach { dropCached(store.resource(it.storageKey())) }
    }

    /** True when the server is stopped or nothing streams and [idleMs] passed since last activity. */
    fun isIdle(idleMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        server == null || (activeRequests.get() == 0 && nowMs - lastActivityMs >= idleMs)

    @Synchronized
    fun stop() {
        server?.stop()
        server = null
    }

    private fun startedPort(): Int? {
        server?.let { return it.listeningPort }
        return try {
            Server().also {
                it.start(socketReadTimeoutMillis, true)
                server = it
            }.listeningPort
        } catch (e: IOException) {
            logcat(LogPriority.ERROR, e) { "Couldn't start the video cache proxy" }
            null
        }
    }

    // The original file name is kept at the end so mpv can still tell HLS playlists by extension.
    private fun proxyUrl(
        port: Int,
        url: HttpUrl,
        cacheKey: String? = null,
        nameFor: (String) -> String = { it },
    ): String {
        val fileName = url.pathSegments.lastOrNull()
            ?.replace(UNSAFE_FILE_NAME_CHARS, "_")
            ?.takeIf { it.isNotBlank() }
            ?.let(nameFor)
            ?: "video"
        val encodedKey = cacheKey?.encodeUtf8()?.base64Url() ?: NO_CACHE_KEY
        return "http://$host:$port/$token/${idOf(url)}/$encodedKey/$fileName"
    }

    private fun idOf(url: HttpUrl): String {
        if (!hidesUrls) return url.toString().encodeUtf8().base64Url()
        // With the token, or anyone could check whether it's a link they know.
        return "$token $url".encodeUtf8().sha256().hex().also {
            synchronized(hiddenUrls) { hiddenUrls[it] = url }
        }
    }

    private fun urlOf(id: String): HttpUrl? =
        if (hidesUrls) synchronized(hiddenUrls) { hiddenUrls[id] } else id.decodeBase64()?.utf8()?.toHttpUrlOrNull()

    private inner class Server : NanoHTTPD(host, 0) {

        override fun useGzipWhenAccepted(response: Response): Boolean = false

        override fun serve(session: IHTTPSession): Response {
            lastActivityMs = System.currentTimeMillis()
            if (host == LOCALHOST) return serveRequest(session)
            // Cast receivers load HLS with XHR, which needs CORS from a server on another origin.
            val response = if (session.method == Method.OPTIONS) {
                newFixedLengthResponse(Response.Status.OK, MIME_PLAINTEXT, "").apply {
                    addHeader("Access-Control-Allow-Methods", "GET, HEAD")
                    addHeader("Access-Control-Allow-Headers", "*")
                }
            } else {
                serveRequest(session)
            }
            return response.apply {
                responseHeaders(mimeType.orEmpty()).forEach { (name, value) -> addHeader(name, value) }
                addHeader("Access-Control-Allow-Origin", "*")
                addHeader("Access-Control-Expose-Headers", "Content-Range, Content-Length, Accept-Ranges")
            }
        }

        private fun serveRequest(session: IHTTPSession): Response {
            val segments = session.uri.trim('/').split('/')
            if (segments.size < 3 || segments[0] != token) {
                return newFixedLengthResponse(Response.Status.FORBIDDEN, MIME_PLAINTEXT, "")
            }
            if (segments[1] == OWN_PLAYLIST_PATH) return ownPlaylistResponse(segments[2])
            val url = urlOf(segments[1])
                ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "")
            // Other people could ask with the key of another video, to see whether it's here or to replace it.
            val cacheKey = segments[2].takeIf { it != NO_CACHE_KEY && !hidesUrls }?.decodeBase64()?.utf8()
            if (session.method == Method.HEAD) return headResponse(url, session.headers)

            return try {
                serveResource(url, session.headers, cacheKey)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Video cache proxy failed for $url" }
                newFixedLengthResponse(BadGateway, MIME_PLAINTEXT, "")
            }
        }

        private fun ownPlaylistResponse(name: String): Response {
            val playlist = synchronized(ownPlaylists) { ownPlaylists[name] }
                ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "")
            return newFixedLengthResponse(Response.Status.OK, HLS_MIME_TYPE, playlist)
        }

        private fun serveResource(url: HttpUrl, requestHeaders: Map<String, String>, cacheKey: String?): Response {
            val forwardedHeaders = withRequiredHeaders(url, forwardedHeaders(requestHeaders))
            val rangeHeader = requestHeaders["range"]
            // Off, in incognito mode or with mpv's own disk cache: nothing is written to disk, playlists are
            // still rewritten so their segments get the required headers too.
            if (!cachingEnabled()) return passThrough(url, forwardedHeaders, rangeHeader, cacheKey)
            val range = rangeHeader?.let {
                ByteRange.parse(it) ?: return passThrough(url, forwardedHeaders, it, cacheKey)
            }
            val start = range?.start ?: 0L
            val onEndReached = { if (prefetchEnabled()) prefetcher.onSegmentPlayed(url, forwardedHeaders) }
            val resource = store.resource(cacheKey ?: url.storageKey())
            resource.touch()
            val owner = cacheKey ?: ownerOf(url)
            prefetcher.onSegmentRequested(url, hasStoredStart = { resource.hasStoredStart() })
            owner?.let(resource::setOwner)
            val videoRequest = VideoRequest(url, forwardedHeaders, resource, cacheKey).apply { replaceOlder(start) }

            if (start == 0L) recentPlaylist(resource, url)?.let { return playlistResponse(it, owner, url) }

            val cachedInfo = resource.readInfo()?.let { checkedInfo(resource, it, url, forwardedHeaders) }
            val firstBlock = start / store.blockSize
            val firstBlockCached = cachedInfo != null &&
                (resource.hasBlock(firstBlock, cachedInfo.length) || resource.hasPartialBlock(firstBlock))
            if (cachedInfo != null && start < cachedInfo.length && firstBlockCached) {
                videoRequest.dropInherited()
                val stream = CachedRangeStream(
                    resource = resource,
                    length = cachedInfo.length,
                    start = start,
                    endInclusive = range.endFor(cachedInfo.length),
                    openUpstream = { offset -> videoRequest.open(offset, cachedInfo.length) },
                    onEndReached = onEndReached,
                    retryDelaysMillis = retryDelays(),
                )
                return rangeResponse(stream, cachedInfo, start, range)
            }

            val blockStart = firstBlock * store.blockSize
            if (cachedInfo != null && start < cachedInfo.length) {
                videoRequest.openInParts(blockStart, cachedInfo.length)?.let { body ->
                    val stream = CachedRangeStream(
                        resource = resource,
                        length = cachedInfo.length,
                        start = start,
                        endInclusive = range.endFor(cachedInfo.length),
                        openUpstream = { offset -> videoRequest.open(offset, cachedInfo.length) },
                        upstream = body,
                        onEndReached = onEndReached,
                        retryDelaysMillis = retryDelays(),
                    )
                    return rangeResponse(stream, cachedInfo, start, range)
                }
            }

            val upstream = try {
                executeWithRetry(
                    upstreamRequest(url, forwardedHeaders, blockStart),
                    shouldRetry = { resource.readPlaylist() == null },
                )
            } catch (e: IOException) {
                // Lets a cached video start without a connection; its segments are on disk already.
                val playlist = resource.readPlaylist() ?: throw e
                return playlistResponse(playlist, owner, url)
            }
            return try {
                serveUpstream(
                    url,
                    upstream,
                    resource,
                    owner,
                    videoRequest,
                    blockStart,
                    start,
                    range,
                    forwardedHeaders,
                    onEndReached,
                )
            } catch (e: Exception) {
                upstream.close()
                throw e
            }
        }

        private fun serveUpstream(
            url: HttpUrl,
            upstream: okhttp3.Response,
            resource: VideoCacheStore.Resource,
            owner: String?,
            videoRequest: VideoRequest,
            blockStart: Long,
            start: Long,
            range: ByteRange?,
            forwardedHeaders: Headers,
            onEndReached: () -> Unit,
        ): Response {
            if (!upstream.isSuccessful) {
                upstream.close()
                lastRefusalMs = System.currentTimeMillis()
                // Signed playlist links expire, while the segments they list may be cached.
                resource.readPlaylist()?.let { return playlistResponse(it, owner, url) }
                return newFixedLengthResponse(status(upstream.code), MIME_PLAINTEXT, "")
            }

            val contentType = upstream.header("Content-Type")
            val finalUrl = upstream.request.url
            if (blockStart == 0L && isPlaylist(upstream, contentType, finalUrl)) {
                val playlist =
                    CachedPlaylist(
                        finalUrl.toString(),
                        contentType,
                        upstream.body.string(),
                        requestUrl = url.toString(),
                    )
                if (HlsPlaylist.isStatic(playlist.body)) resource.writePlaylist(playlist)
                return playlistResponse(playlist, owner, url)
            }

            val length = when {
                upstream.code == PARTIAL_CONTENT -> ByteRange.totalLength(upstream.header("Content-Range"))
                blockStart == 0L -> upstream.body.contentLength().takeIf { it >= 0 }
                else -> null
            }
            if (length == null && start == 0L && range?.end == null && upstream.isWholeUnsizedBody()) {
                val stream = unsizedStream(url, upstream, resource, onEndReached)
                return newChunkedResponse(Response.Status.OK, contentType ?: DEFAULT_MIME_TYPE, tracked(stream))
            }
            if (length == null) {
                // Without a known length or range support the bytes can't be split into blocks.
                upstream.close()
                return passThrough(url, forwardedHeaders, range?.header, cacheKey = null)
            }
            if (start >= length) {
                upstream.close()
                return newFixedLengthResponse(RangeNotSatisfiable, MIME_PLAINTEXT, "")
            }

            val info = CachedResourceInfo(length, contentType, url.toString())
            resource.writeInfo(info)
            val stream = CachedRangeStream(
                resource = resource,
                length = length,
                start = start,
                endInclusive = range.endFor(length),
                openUpstream = { offset -> videoRequest.open(offset, length) },
                upstream = videoRequest.continueFrom(UpstreamBody(upstream.body.byteStream(), blockStart), length),
                onEndReached = onEndReached,
                retryDelaysMillis = retryDelays(),
            )
            return rangeResponse(stream, info, start, range)
        }

        private fun playlistResponse(playlist: CachedPlaylist, owner: String?, requestUrl: HttpUrl): Response {
            val baseUrl = playlist.url.toHttpUrl()
            if (cachingEnabled()) prefetcher.registerPlaylist(HlsPlaylist.mediaSegments(playlist.body, baseUrl))
            val headers = requiredHeadersOf(requestUrl)
            val rewritten = HlsPlaylist.rewrite(playlist.body, baseUrl) { listedUrl, isMedia ->
                owner?.let { registerOwner(listedUrl, it) }
                headers?.let { registerRequiredHeaders(listedUrl, it) }
                if (isMedia) {
                    proxyUrl(listeningPort, listedUrl) { HlsPlaylist.segmentFileName(it, playlist.body) }
                } else {
                    proxyUrl(listeningPort, listedUrl)
                }
            }
            return newFixedLengthResponse(Response.Status.OK, playlist.contentType ?: HLS_MIME_TYPE, rewritten)
        }

        private fun rangeResponse(
            stream: CachedRangeStream,
            info: CachedResourceInfo,
            start: Long,
            range: ByteRange?,
        ): Response {
            val end = range.endFor(info.length)
            val status = if (range != null) Response.Status.PARTIAL_CONTENT else Response.Status.OK
            return newFixedLengthResponse(
                status,
                info.contentType ?: DEFAULT_MIME_TYPE,
                tracked(stream),
                end - start + 1,
            )
                .apply {
                    addHeader("Accept-Ranges", "bytes")
                    if (range != null) addHeader("Content-Range", "bytes $start-$end/${info.length}")
                }
        }

        // Cast receivers may check a video with HEAD; answering it like GET would send the body.
        private fun headResponse(url: HttpUrl, requestHeaders: Map<String, String>): Response {
            val headers = withRequiredHeaders(url, forwardedHeaders(requestHeaders))
            val request = Request.Builder().url(url).headers(headers).head().build()
            return executeWithRetry(request).use { upstream ->
                newFixedLengthResponse(status(upstream.code), upstream.header("Content-Type") ?: DEFAULT_MIME_TYPE, "")
                    .apply {
                        upstream.header("Content-Length")?.let { addHeader("Content-Length", it) }
                        upstream.header("Accept-Ranges")?.let { addHeader("Accept-Ranges", it) }
                    }
            }
        }

        // Forwards the request exactly as mpv sent it and returns the host's answer unchanged.
        private fun passThrough(
            url: HttpUrl,
            forwardedHeaders: Headers,
            rangeHeader: String?,
            cacheKey: String?,
        ): Response {
            val resource = store.resource(cacheKey ?: url.storageKey())
            val start = rangeHeader?.let(ByteRange::parse)?.start ?: 0L
            val videoRequest = VideoRequest(url, forwardedHeaders, resource, cacheKey).apply { replaceOlder(start) }
            val request = Request.Builder().url(url).headers(forwardedHeaders)
                .apply { rangeHeader?.let { header("Range", it) } }
                .build()
            val upstream = executeWithRetry(request)
            return try {
                val finalUrl = upstream.request.url
                val upstreamType = upstream.header("Content-Type")
                if (upstream.isSuccessful && isPlaylist(upstream, upstreamType, finalUrl)) {
                    val playlist = CachedPlaylist(finalUrl.toString(), upstreamType, upstream.use { it.body.string() })
                    return playlistResponse(playlist, null, url)
                }
                val body = upstream.body
                val contentType = upstreamType ?: DEFAULT_MIME_TYPE
                val stream = tracked(videoRequest.continueToEnd(upstream))
                val response = if (body.contentLength() >= 0) {
                    newFixedLengthResponse(status(upstream.code), contentType, stream, body.contentLength())
                } else {
                    newChunkedResponse(status(upstream.code), contentType, stream)
                }
                upstream.header("Content-Range")?.let { response.addHeader("Content-Range", it) }
                upstream.header("Accept-Ranges")?.let { response.addHeader("Accept-Ranges", it) }
                response
            } catch (e: Exception) {
                upstream.close()
                throw e
            }
        }
    }

    /**
     * Downloads the start of [url] into the cache before it's played: the first segments of an
     * HLS stream, in its highest quality as mpv picks by default, or the first blocks of a file.
     */
    fun warmUp(url: String, headers: Headers, cacheKey: String? = null) {
        val httpUrl = url.toHttpUrlOrNull() ?: return
        val requestHeaders = forwardedHeaders(headers.associate { (name, value) -> name to value })
        warmUp(httpUrl, requestHeaders, store.resource(cacheKey ?: httpUrl.storageKey()), cacheKey, isVariant = false)
    }

    private fun warmUp(
        url: HttpUrl,
        headers: Headers,
        resource: VideoCacheStore.Resource,
        owner: String?,
        isVariant: Boolean,
    ) {
        if (!cachingEnabled() || resource.hasStart(WARM_UP_BYTES)) return
        owner?.let(resource::setOwner)
        val playlist = client.newCall(upstreamRequest(url, headers, 0)).execute().use { response ->
            if (!response.isSuccessful) return
            val contentType = response.header("Content-Type")
            val finalUrl = response.request.url
            if (isPlaylist(response, contentType, finalUrl)) {
                CachedPlaylist(finalUrl.toString(), contentType, response.body.string(), requestUrl = url.toString())
            } else {
                null
            }
        }
        if (playlist == null) {
            downloadToCache(url, headers, resource, maxBytes = WARM_UP_BYTES)
            return
        }
        val finalUrl = playlist.url.toHttpUrl()
        if (HlsPlaylist.isStatic(playlist.body)) resource.writePlaylist(playlist)
        val variant = HlsPlaylist.highestVariant(playlist.body, finalUrl)
        when {
            variant != null -> if (!isVariant) {
                owner?.let { registerOwner(variant, it) }
                warmUp(variant, headers, store.resource(variant.storageKey()), owner, isVariant = true)
            }

            else -> HlsPlaylist.mediaSegments(playlist.body, finalUrl)
                .take(WARM_UP_SEGMENTS)
                .onEach { segment -> owner?.let { registerOwner(segment, it) } }
                .filterNot { store.resource(it.storageKey()).isComplete() }
                .forEach { downloadToCache(it, headers, store.resource(it.storageKey())) }
        }
    }

    // Only remembered here: a playlist lists many segments that may never be cached.
    // Short enough that the player, which gives up on a silent connection after 10 s, is still waiting.
    private fun retryDelays(): List<Long> = if (retryFailedParts()) RETRY_DELAYS_MILLIS else emptyList()

    private fun executeWithRetry(request: Request, shouldRetry: () -> Boolean = { true }): okhttp3.Response {
        var lastError: IOException = try {
            return client.newCall(request).execute()
        } catch (e: IOException) {
            if (!shouldRetry()) throw e
            e
        }
        for (delayMs in retryDelays()) {
            try {
                Thread.sleep(delayMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw lastError
            }
            try {
                return client.newCall(request).execute()
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError
    }

    private fun tracked(stream: InputStream): InputStream {
        activeRequests.incrementAndGet()
        lastActivityMs = System.currentTimeMillis()
        return object : FilterInputStream(stream) {
            private val closed = AtomicBoolean()

            override fun read(): Int = super.read().also { lastActivityMs = System.currentTimeMillis() }

            override fun read(b: ByteArray, off: Int, len: Int): Int =
                super.read(b, off, len).also { lastActivityMs = System.currentTimeMillis() }

            override fun close() {
                if (closed.compareAndSet(false, true)) activeRequests.decrementAndGet()
                super.close()
            }
        }
    }

    private fun registerOwner(url: HttpUrl, owner: String) {
        synchronized(resourceOwners) { resourceOwners[url.toString()] = owner }
    }

    private fun ownerOf(url: HttpUrl): String? = synchronized(resourceOwners) { resourceOwners[url.toString()] }

    private fun isPlaylist(upstream: okhttp3.Response, contentType: String?, url: HttpUrl): Boolean =
        HlsPlaylist.isPlaylist(contentType, url) ||
            HlsPlaylist.startsLikePlaylist(upstream.peekBody(PLAYLIST_PEEK_BYTES).string())

    private fun downloadToCache(
        url: HttpUrl,
        headers: Headers,
        resource: VideoCacheStore.Resource = store.resource(url.storageKey()),
        maxBytes: Long = Long.MAX_VALUE,
        calls: Call.Factory = client,
        onResumable: () -> Unit = {},
    ) {
        ownerOf(url)?.let(resource::setOwner)
        val response = calls.newCall(upstreamRequest(url, headers, 0)).execute()
        val length = when (response.code) {
            PARTIAL_CONTENT -> ByteRange.totalLength(response.header("Content-Range"))
            OK -> response.body.contentLength().takeIf { it >= 0 }
            else -> null
        }
        if (length == null && maxBytes == Long.MAX_VALUE && response.isWholeUnsizedBody()) {
            unsizedStream(url, response, resource).use(::readToEnd)
            return
        }
        if (length == null || length == 0L) {
            response.close()
            return
        }
        resource.writeInfo(CachedResourceInfo(length, response.header("Content-Type"), url.toString()))
        val upstream = UpstreamBody(response.body.byteStream(), 0)
        val end = minOf(length, maxBytes) - 1
        CachedRangeStream(
            resource,
            length,
            0,
            end,
            { openUpstream(url, headers, it, length, resource, calls) },
            upstream,
            retryDelaysMillis = retryDelays(),
        ).use { stream ->
            if (stream.read() != -1) onResumable()
            readToEnd(stream)
        }
    }

    private fun readToEnd(stream: InputStream) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (!Thread.currentThread().isInterrupted && stream.read(buffer) != -1) Unit
    }

    /**
     * Whether this is a complete body without a declared size whose end can be told from a dropped connection, so
     * a cut-short one is never stored as complete.
     */
    private fun Response.isWholeUnsizedBody(): Boolean =
        code == OK && (protocol == Protocol.HTTP_2 || header("Transfer-Encoding").equals("chunked", ignoreCase = true))

    private fun unsizedStream(
        url: HttpUrl,
        response: Response,
        resource: VideoCacheStore.Resource,
        onEndReached: () -> Unit = {},
    ) = UnsizedCacheStream(
        resource = resource,
        upstream = response.body.byteStream(),
        contentType = response.header("Content-Type"),
        url = url.toString(),
        maxBytes = MAX_UNSIZED_BYTES,
        onEndReached = onEndReached,
    )

    /**
     * The playlist received for [url] a short while ago, so reopening a video doesn't wait for its host. Its links
     * have to last a whole playback anyway, but once the host refuses one, older playlists aren't trusted.
     */
    private fun recentPlaylist(resource: VideoCacheStore.Resource, url: HttpUrl): CachedPlaylist? {
        val sinceRefusal = System.currentTimeMillis() - lastRefusalMs
        return resource.readRecentPlaylist(url.toString(), minOf(RECENT_PLAYLIST_MILLIS, sinceRefusal))
    }

    /** A request for the video at [url], which can be downloaded over several connections while it's the latest one. */
    private inner class VideoRequest(
        private val url: HttpUrl,
        private val headers: Headers,
        private val resource: VideoCacheStore.Resource,
        private val cacheKey: String?,
    ) {
        @Volatile
        private var parallelParts: ParallelPartStream? = null

        private var inherited = emptyList<ResourcePart>()

        /**
         * Only for a video that is a single file, the one requested with its [cacheKey]: HLS segments are small and
         * already downloaded in parallel. An extension's own server does the slow work itself, so it is left alone.
         *
         * An older request may still be running, and retrying, when the player has already moved to another position.
         */
        private val canUseParts: Boolean
            get() = cacheKey != null && prefetchEnabled() && !url.toString().isLoopbackUrl() && isLatest

        private val isLatest: Boolean get() = latestRequests[url] === this

        /**
         * Takes over what the previous request was downloading. mpv repeats its request when it had to wait too long,
         * and would otherwise lose the parts after the one it waited for.
         */
        fun replaceOlder(start: Long) {
            if (cacheKey == null) return
            inherited = latestRequests.put(url, this)?.parallelParts?.handOver(start).orEmpty()
        }

        fun dropInherited() {
            inherited.forEach(ResourcePart::cancel)
            inherited = emptyList()
        }

        fun open(offset: Long, length: Long): UpstreamBody =
            openInParts(offset, length) ?: continueFrom(openUpstream(url, headers, offset, length, resource), length)

        /**
         * Opens a video of a host already known to be slow directly over several connections.
         *
         * @return null for the other hosts, and when the first part is refused: a normal request then gets the reason.
         */
        fun openInParts(offset: Long, length: Long): UpstreamBody? {
            if (url.host !in slowHosts || !canUseParts) return null
            val parts = startInParallel(null, offset, length)
            return try {
                parts.awaitFirstPart()
                UpstreamBody(parts, offset)
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "Going on with a single connection" }
                parts.close()
                null
            }
        }

        /** Adds connections to an already open [body] if its host is slow. */
        fun continueFrom(body: UpstreamBody, length: Long): UpstreamBody {
            if (!canUseParts) return body
            return UpstreamBody(startInParallel(body.stream, body.offset, length), body.offset)
        }

        /** The body of [response], over several connections if it reaches the end of the video and its host is slow. */
        fun continueToEnd(response: okhttp3.Response): InputStream {
            val body = response.body
            val contentRange = response.header("Content-Range")
            val total = when (response.code) {
                OK -> body.contentLength()
                PARTIAL_CONTENT -> ByteRange.totalLength(contentRange)
                else -> null
            }
            if (total == null || body.contentLength() !in 1..total) return body.byteStream()
            val start = total - body.contentLength()
            val reachesEnd = response.code == OK || contentRange?.trim() == "bytes $start-${total - 1}/$total"
            if (!reachesEnd) return body.byteStream()
            return continueFrom(UpstreamBody(body.byteStream(), start), total).stream
        }

        private fun startInParallel(source: InputStream?, offset: Long, length: Long): ParallelPartStream {
            val stream = ParallelPartStream(
                source = source,
                offset = offset,
                length = length,
                executor = partExecutor,
                requestPart = { start, end -> partRequest(url, headers, start, end, length) },
                reopen = { position -> openUpstream(url, headers, position, length, resource).stream },
                inherited = inherited,
                isKnownSlow = url.host in slowHosts,
                onSlowHost = { slowHosts += url.host },
            )
            inherited = emptyList()
            parallelParts = stream
            if (!isLatest) stream.handOver(Long.MAX_VALUE)
            return stream
        }
    }

    private fun partRequest(url: HttpUrl, headers: Headers, start: Long, end: Long, length: Long): PartRequest {
        val call = partClient.newCall(upstreamRequest(url, headers, start, end))
        return object : PartRequest {
            override fun open(): InputStream {
                val response = call.execute()
                val isRequestedPart = response.code == PARTIAL_CONTENT &&
                    response.header("Content-Range")?.trim() == "bytes $start-$end/$length"
                if (!isRequestedPart) {
                    response.close()
                    throw IOException("Unexpected answer for a part at $start: ${response.code}")
                }
                return response.body.byteStream()
            }

            override fun cancel() = call.cancel()
        }
    }

    private fun openUpstream(
        url: HttpUrl,
        headers: Headers,
        offset: Long,
        expectedLength: Long,
        resource: VideoCacheStore.Resource,
        calls: Call.Factory = client,
    ): UpstreamBody {
        val response = calls.newCall(upstreamRequest(url, headers, offset)).execute()
        if (response.code == OK && offset > 0 && response.body.contentLength() in setOf(-1L, expectedLength)) {
            return ignoredRangeBody(response, offset)
        }
        val length = when (response.code) {
            PARTIAL_CONTENT -> ByteRange.totalLength(response.header("Content-Range"))
            OK -> response.body.contentLength().takeIf { offset == 0L }
            else -> null
        }
        if (length != expectedLength) {
            response.close()
            // The cached blocks belong to another version of the file.
            if (length != null) resource.delete()
            throw IOException("Unexpected answer at $offset: ${response.code}, length $length")
        }
        return UpstreamBody(response.body.byteStream(), offset)
    }

    /**
     * Some servers, extensions' local ones among them, answer a range request with the whole file.
     * Its first [offset] bytes are dropped so reading resumes where it stopped instead of failing
     * and leaving the player waiting.
     */
    private fun ignoredRangeBody(response: Response, offset: Long): UpstreamBody {
        val source = response.body.source()
        try {
            source.skip(offset)
        } catch (e: IOException) {
            response.close()
            throw e
        }
        return UpstreamBody(source.inputStream(), offset)
    }

    /**
     * A video cached under a [cacheKey] may come back with another URL, such as a new token or the
     * port of an extension's local server. Its size is checked with a one-byte request before the
     * stored bytes are used; when it differs they belong to another file and are dropped.
     */
    private fun checkedInfo(
        resource: VideoCacheStore.Resource,
        info: CachedResourceInfo,
        url: HttpUrl,
        headers: Headers,
    ): CachedResourceInfo? {
        if (info.url?.toHttpUrlOrNull()?.storageKey() == url.storageKey()) return info
        val length = try {
            headLength(url, headers) ?: client.newCall(upstreamRequest(url, headers, 0, 0)).execute().use { response ->
                if (response.code == PARTIAL_CONTENT) ByteRange.totalLength(response.header("Content-Range")) else null
            }
        } catch (_: IOException) {
            // Without a connection the stored bytes are all there is; a wrong size fails later.
            return info
        }
        if (length != info.length || !startMatches(resource, info, url, headers)) {
            resource.delete()
            return null
        }
        return info.copy(url = url.toString()).also(resource::writeInfo)
    }

    // The same size doesn't prove it's the same file, so the first bytes are compared too. Only a
    // few kilobytes: Mega's local server decrypts whatever is requested.
    private fun startMatches(
        resource: VideoCacheStore.Resource,
        info: CachedResourceInfo,
        url: HttpUrl,
        headers: Headers,
    ): Boolean {
        // Without the cached start there's nothing to compare, so the blocks can't be trusted.
        val cachedStart =
            resource.readBlock(0, info.length) ?: resource.readPartialBlock(0, info.length) ?: return false
        val sampleSize = minOf(IDENTITY_SAMPLE_BYTES, cachedStart.size)
        val freshStart = try {
            client.newCall(upstreamRequest(url, headers, 0, sampleSize - 1L)).execute().use { response ->
                if (!response.isSuccessful) return false
                response.body.source().readByteArray(sampleSize.toLong())
            }
        } catch (_: EOFException) {
            return false
        } catch (_: IOException) {
            return true
        }
        return freshStart.contentEquals(cachedStart.copyOf(sampleSize))
    }

    // Tried first: the local server of Mega answers it without contacting MEGA, while the
    // one-byte request has to fetch and decrypt data.
    private fun headLength(url: HttpUrl, headers: Headers): Long? {
        val request = Request.Builder().url(url).headers(headers).head().build()
        return client.newCall(request).execute().use { response ->
            response.header("Content-Length")?.toLongOrNull()?.takeIf { response.isSuccessful && it > 0 }
        }
    }

    private fun upstreamRequest(url: HttpUrl, headers: Headers, offset: Long, end: Long? = null): Request =
        Request.Builder().url(url).headers(headers)
            .header("Range", "bytes=$offset-${end ?: ""}")
            .build()

    private fun registerRequiredHeaders(url: HttpUrl, headers: Headers) {
        synchronized(requiredHeaders) { requiredHeaders[url.toString()] = headers }
    }

    private fun requiredHeadersOf(url: HttpUrl): Headers? = synchronized(requiredHeaders) {
        requiredHeaders[url.toString()]
    }

    // Only fills what the player didn't send, its own headers always win. Those of other people don't.
    private fun withRequiredHeaders(url: HttpUrl, headers: Headers): Headers {
        val required = requiredHeadersOf(url) ?: return headers
        return headers.newBuilder().apply {
            if (hidesUrls) required.names().forEach(::removeAll)
            required.forEach { (name, value) -> if (hidesUrls || headers[name] == null) add(name, value) }
        }.build()
    }

    /** Stops downloading segments ahead, e.g. when the player closes or moves to another episode. */
    fun stopPrefetching() {
        prefetcher.cancelAll()
    }

    private fun forwardedHeaders(requestHeaders: Map<String, String>): Headers {
        val builder = Headers.Builder()
        requestHeaders.forEach { (name, value) ->
            val lowercaseName = name.lowercase()
            val dropped = lowercaseName in NOT_FORWARDED_HEADERS ||
                (host != LOCALHOST && isCastDeviceHeader(lowercaseName))
            if (!dropped) builder.add(name, value)
        }
        // Compressed bodies don't map to byte ranges.
        builder["Accept-Encoding"] = "identity"
        return builder.build()
    }

    private fun status(code: Int): NanoHTTPD.Response.IStatus =
        NanoHTTPD.Response.Status.lookup(code) ?: object : NanoHTTPD.Response.IStatus {
            override fun getDescription() = "$code"
            override fun getRequestStatus() = code
        }

    private object BadGateway : NanoHTTPD.Response.IStatus {
        override fun getDescription() = "502 Bad Gateway"
        override fun getRequestStatus() = 502
    }

    private object RangeNotSatisfiable : NanoHTTPD.Response.IStatus {
        override fun getDescription() = "416 Range Not Satisfiable"
        override fun getRequestStatus() = 416
    }

    companion object {
        private const val LOCALHOST = "127.0.0.1"
        private const val MAX_RESOURCE_OWNERS = 5000
        private const val IDENTITY_SAMPLE_BYTES = 4096
        private const val OK = 200
        private const val PARTIAL_CONTENT = 206
        private const val PLAYLIST_PEEK_BYTES = 16L
        private const val NO_CACHE_KEY = "-"
        private const val WARM_UP_SEGMENTS = 2
        private const val WARM_UP_BYTES = 4L * 1024 * 1024
        private const val EXTENSION_SERVER_READ_TIMEOUT_SECONDS = 30
        private const val CAST_UPSTREAM_READ_TIMEOUT_SECONDS = 30L
        private const val CAST_SOCKET_READ_TIMEOUT_MILLIS = 3 * 60 * 1000
        private const val OWN_PLAYLIST_PATH = "playlist"
        private const val MAX_OWN_PLAYLISTS = 200
        private const val HLS_MIME_TYPE = "application/vnd.apple.mpegurl"
        private const val DEFAULT_MIME_TYPE = "application/octet-stream"
        private val UNSAFE_FILE_NAME_CHARS = Regex("[^A-Za-z0-9._-]")

        // Hosts like Voe answer 403 to a cast device's user agent (CrKey), so the receiver's own
        // identity is never passed on; the source's headers or the app's user agent go instead.
        private val CAST_DEVICE_HEADERS = setOf("user-agent", "origin", "referer", "cookie")

        // The receiver's Sec-Fetch-* and client hints describe its own page, a cross-site request,
        // and some hosts (zilla-networks) refuse those; the video's own headers say what they expect.
        private fun isCastDeviceHeader(lowercaseName: String) =
            lowercaseName in CAST_DEVICE_HEADERS || lowercaseName.startsWith("sec-")

        // NanoHTTPD adds remote-addr and http-client-ip; the rest are about the local connection.
        private val NOT_FORWARDED_HEADERS = setOf(
            "host", "range", "connection", "keep-alive", "accept-encoding", "te", "upgrade",
            "transfer-encoding", "proxy-connection", "remote-addr", "http-client-ip",
        )

        /**
         * Identifies a video by what it is instead of its URL, which can change between plays:
         * signed links get new tokens and Mega streams get a new local port. Different files under
         * the same key are told apart by their size, see [checkedInfo].
         */
        fun cacheKey(sourceId: Long, episodeUrl: String, hosterName: String, videoTitle: String): String =
            "${episodePrefix(sourceId, episodeUrl)}$hosterName|$videoTitle"

        private fun episodePrefix(sourceId: Long, episodeUrl: String) = "$sourceId|$episodeUrl|"

        /** Deletes what was cached for these episodes, whatever hoster played them. */
        fun clearEpisodes(context: Context, sourceId: Long, episodeUrls: Collection<String>) {
            sharedStore(context).clearOwned(ownedByEpisodes(sourceId, episodeUrls))
        }

        fun episodesSizeBytes(context: Context, sourceId: Long, episodeUrls: Collection<String>): Long =
            sharedStore(context).ownedSizeBytes(ownedByEpisodes(sourceId, episodeUrls))

        fun sourceSizeBytes(context: Context, sourceId: Long): Long =
            sharedStore(context).ownedSizeBytes(ownedBySource(sourceId))

        private fun ownedByEpisodes(sourceId: Long, episodeUrls: Collection<String>): (String) -> Boolean {
            val prefixes = episodeUrls.map { episodePrefix(sourceId, it) }
            return { owner -> prefixes.any(owner::startsWith) }
        }

        /**
         * Eviction order while [playingKey] plays: the other videos of its episode (other servers or
         * qualities) go first, then the [otherEpisodeUrls] of the anime, then the rest by age.
         */
        fun preferEvictingOtherVideos(
            context: Context,
            sourceId: Long,
            episodeUrl: String,
            playingKey: String,
            otherEpisodeUrls: Collection<String>,
        ) {
            sharedStore(context).evictionGroup = evictionGroups(sourceId, episodeUrl, playingKey, otherEpisodeUrls)
        }

        internal fun evictionGroups(
            sourceId: Long,
            episodeUrl: String,
            playingKey: String,
            otherEpisodeUrls: Collection<String>,
        ): (String?) -> Int {
            val episodeVideoPrefix = episodePrefix(sourceId, episodeUrl)
            val isOtherEpisode = ownedByEpisodes(sourceId, otherEpisodeUrls)
            return { owner ->
                when {
                    owner == null || owner == playingKey -> 2
                    owner.startsWith(episodeVideoPrefix) -> 0
                    isOtherEpisode(owner) -> 1
                    else -> 2
                }
            }
        }

        private fun ownedBySource(sourceId: Long): (String) -> Boolean = { owner -> owner.startsWith("$sourceId|") }

        /** Clears the episodes once they're seen or downloaded, unless the user turned it off. */
        fun clearFinishedEpisodes(context: Context, sourceId: Long, episodeUrls: Collection<String>) {
            if (episodeUrls.isEmpty()) return
            if (!context.applicationContext.appGraph.playerPreferences.clearVideoCacheWhenDone().get()) return
            clearEpisodes(context, sourceId, episodeUrls)
        }

        fun clearSource(context: Context, sourceId: Long) {
            sharedStore(context).clearOwned(ownedBySource(sourceId))
        }

        /** Proxy used by the player; null when the video cache is turned off. */
        fun shared(context: Context): VideoCacheProxy? {
            val preferences = context.applicationContext.appGraph.playerPreferences
            return instance(context).takeIf { preferences.videoCacheEnabled() || preferences.usesMpvDiskCache() }
        }

        /**
         * Proxy that adds the headers a host requires, for players that can't send them. It works
         * with the video cache off too, then nothing is stored.
         */
        fun headerProxy(context: Context): VideoCacheProxy = instance(context)

        /** Stops downloading ahead, if the proxy was ever started. */
        fun stopPrefetching() {
            sharedInstance?.stopPrefetching()
        }

        /** Store of the shared proxy, also available while the cache is off so it can be cleared. */
        fun sharedStore(context: Context): VideoCacheStore {
            return sharedStoreInstance ?: synchronized(this) {
                sharedStoreInstance ?: createStore(context.applicationContext).also { sharedStoreInstance = it }
            }
        }

        @Volatile
        private var sharedInstance: VideoCacheProxy? = null

        @Volatile
        private var sharedStoreInstance: VideoCacheStore? = null

        private var castInstance: VideoCacheProxy? = null

        /** Whether the LAN cast proxy is currently serving or was active within [idleMs]. */
        @Synchronized
        fun isCastProxyActive(idleMs: Long): Boolean = castInstance?.let { !it.isIdle(idleMs) } == true

        /** Closes the proxy open on the local network, once the cast session ends. */
        @Synchronized
        fun stopCastProxy() {
            castInstance?.stop()
            castInstance = null
        }

        /** Same as [dropCached] for the proxy cast videos are served from. */
        @Synchronized
        fun dropCastCached(proxiedUrl: String) {
            castInstance?.dropCached(proxiedUrl)
        }

        /**
         * Proxy a cast device reaches over the local network at [lanAddress]. Receivers can't send
         * the headers most hosts require, so the proxy adds the ones given in [proxyUrl]; it also
         * makes streams served on the phone's loopback, like Mega's, reachable.
         */
        @Synchronized
        fun castProxy(context: Context, lanAddress: String): VideoCacheProxy {
            castInstance?.takeIf { it.host == lanAddress }?.let { return it }
            castInstance?.stop()
            return newLanProxy(context, lanAddress).also { castInstance = it }
        }

        internal fun newLanProxy(
            context: Context,
            lanAddress: String,
            responseHeaders: (mimeType: String) -> Map<String, String> = { emptyMap() },
            hidesUrls: Boolean = false,
        ): VideoCacheProxy {
            val shared = instance(context)
            val castClient = shared.client.newBuilder()
                .readTimeout(CAST_UPSTREAM_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()
            return VideoCacheProxy(
                client = castClient,
                store = shared.store,
                prefetchEnabled = shared.prefetchEnabled,
                // A receiver doesn't have mpv's disk cache, so it keeps using this one
                cachingEnabled = { context.applicationContext.appGraph.keepsVideos() },
                retryFailedParts = { true },
                host = lanAddress,
                socketReadTimeoutMillis = CAST_SOCKET_READ_TIMEOUT_MILLIS,
                responseHeaders = responseHeaders,
                hidesUrls = hidesUrls,
            )
        }

        @Volatile
        private var previewInstance: VideoCacheProxy? = null

        /**
         * Proxy for the frames shown while seeking; null when the video cache is turned off. It shares
         * the player's store, but not its requests: a frame from elsewhere in the video would cancel
         * what is being downloaded to play, or start downloading ahead from there.
         */
        fun previews(context: Context): VideoCacheProxy? {
            val shared = shared(context) ?: return null
            return previewInstance ?: synchronized(this) {
                previewInstance ?: VideoCacheProxy(
                    client = shared.client,
                    store = shared.store,
                    prefetchEnabled = { false },
                    cachingEnabled = shared.cachingEnabled,
                ).also { previewInstance = it }
            }
        }

        private fun instance(context: Context): VideoCacheProxy {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: create(context.applicationContext).also { sharedInstance = it }
            }
        }

        private fun createStore(context: Context): VideoCacheStore {
            val preferences = context.appGraph.playerPreferences
            return VideoCacheStore(
                dir = File(context.cacheDir, "video_cache"),
                maxBytes = { preferences.videoCacheMaxMegabytes().get() * BYTES_PER_MEGABYTE },
            )
        }

        private fun create(context: Context): VideoCacheProxy {
            val graph = context.appGraph
            val preferences = graph.playerPreferences
            val client = OkHttpClient.Builder()
                .dns(LoopbackDns(graph.networkHelper.client.dns))
                .connectTimeout(30, TimeUnit.SECONDS)
                // Under the player's 10 s network timeout, so a stalled download is resumed by the
                // proxy before the player drops the segment.
                .readTimeout(8, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    // An extension's local server works out each part before sending its first byte,
                    // which takes longer than a host that only streams a file
                    if (chain.request().url.toString().isLoopbackUrl()) {
                        chain.withReadTimeout(EXTENSION_SERVER_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .proceed(chain.request())
                    } else {
                        chain.proceed(chain.request())
                    }
                }
                .addInterceptor(UserAgentInterceptor(graph.networkHelper::defaultUserAgentProvider))
                .build()
            return VideoCacheProxy(
                client = client,
                store = sharedStore(context),
                prefetchEnabled = { preferences.prefetchVideoSegments().get() },
                cachingEnabled = { graph.keepsVideos() && !preferences.usesMpvDiskCache() },
                retryFailedParts = { preferences.retryFailedVideoParts().get() },
            )
        }

        private fun AppGraph.keepsVideos() =
            playerPreferences.videoCacheEnabled() && !basePreferences.incognitoMode.get()

        private fun PlayerPreferences.videoCacheEnabled() = videoCacheMaxMegabytes().get() > 0

        private fun PlayerPreferences.usesMpvDiskCache() = videoDiskCache().get() == VideoDiskCache.Mpv

        private const val BYTES_PER_MEGABYTE = 1024L * 1024
        private const val PART_THREADS = ParallelPartStream.CONNECTIONS + ParallelPartStream.SPARE_CONNECTIONS
        private const val PART_THREAD_IDLE_SECONDS = 30L
        private const val RECENT_PLAYLIST_MILLIS = 30 * 60 * 1000L

        // Far more than a segment takes; an endless stream must not fill the cache.
        private const val MAX_UNSIZED_BYTES = 64 * BYTES_PER_MEGABYTE
        private val RETRY_DELAYS_MILLIS = listOf(500L, 1_000L, 2_000L)
    }
}
