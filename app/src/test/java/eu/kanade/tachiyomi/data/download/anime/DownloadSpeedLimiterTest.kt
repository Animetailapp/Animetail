package eu.kanade.tachiyomi.data.download.anime

import fi.iki.elonen.NanoHTTPD
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

class DownloadSpeedLimiterTest {

    private val video = Random(1).nextBytes(1024 * 1024)
    private val host = object : NanoHTTPD("127.0.0.1", 0) {
        override fun serve(session: IHTTPSession): Response =
            newFixedLengthResponse(Response.Status.OK, "video/mp4", ByteArrayInputStream(video), video.size.toLong())
    }

    @Volatile
    private var limit = 0
    private val limiter = DownloadSpeedLimiter { limit }

    @BeforeEach
    fun beforeEach() = host.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)

    @AfterEach
    fun afterEach() = host.stop()

    private fun download(): Duration {
        val client = OkHttpClient.Builder().addInterceptor(limiter).build()
        val request = Request.Builder().url("http://127.0.0.1:${host.listeningPort}/video.mp4").build()
        return measureTime {
            client.newCall(request).execute().use {
                it.body.contentLength() shouldBe video.size.toLong()
                it.body.bytes().contentEquals(video) shouldBe true
            }
        }
    }

    @Test
    fun `downloads at the same time share the limit`() {
        limit = 1024
        val executor = Executors.newFixedThreadPool(2)
        val elapsed = measureTime {
            executor.invokeAll(List(2) { Callable { download() } }).forEach { it.get() }
        }
        executor.shutdown()

        elapsed shouldBeGreaterThan 1500.milliseconds
    }

    @Test
    fun `removing the limit applies to the next request`() {
        limit = 1024
        download() shouldBeGreaterThan 600.milliseconds

        limit = 0
        download() shouldBeLessThan 1.seconds
    }

    @Test
    fun `a low limit doesn't allow downloading ahead`() {
        limiter.allowsReadAhead shouldBe true
        limit = 500
        limiter.allowsReadAhead shouldBe false
        limit = 5000
        limiter.allowsReadAhead shouldBe true
    }
}
