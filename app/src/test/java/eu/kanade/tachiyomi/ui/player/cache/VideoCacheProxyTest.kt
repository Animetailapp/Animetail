package eu.kanade.tachiyomi.ui.player.cache

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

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
