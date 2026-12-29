package eu.kanade.tachiyomi.data.download.anime

import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Throttler
import okio.buffer

/**
 * Slows down the responses of every client it is added to, so that all of them together stay under
 * [limitKibPerSecond]. A changed limit applies from the next request on.
 *
 * @param limitKibPerSecond the limit in KiB/s, or 0 for no limit.
 */
internal class DownloadSpeedLimiter(private val limitKibPerSecond: () -> Int) : Interceptor {

    private val throttler = Throttler()

    /**
     * Whether downloading ahead is safe under the current limit. Parts fetched at the same time share
     * the limit and FFmpeg only gets a part once it is complete, so a low limit would look like a
     * stalled download.
     */
    val allowsReadAhead: Boolean
        get() = limitKibPerSecond().let { it <= 0 || it >= MIN_READ_AHEAD_KIB_PER_SECOND }

    override fun intercept(chain: Interceptor.Chain): Response {
        val limit = limitKibPerSecond().coerceAtLeast(0)
        throttler.bytesPerSecond(limit * 1024L)
        val response = chain.proceed(chain.request())
        if (limit == 0) return response
        val body = response.body
        return response.newBuilder()
            .body(throttler.source(body.source()).buffer().asResponseBody(body.contentType(), body.contentLength()))
            .build()
    }

    private companion object {
        const val MIN_READ_AHEAD_KIB_PER_SECOND = 2048
    }
}
