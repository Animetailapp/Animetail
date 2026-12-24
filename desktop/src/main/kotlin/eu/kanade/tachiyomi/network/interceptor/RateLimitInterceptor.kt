package eu.kanade.tachiyomi.network.interceptor

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.util.concurrent.TimeUnit
import kotlin.time.Duration

class RateLimitInterceptor(
    private val permits: Int,
    private val periodMillis: Long,
) : Interceptor {
    private val timestamps = ArrayDeque<Long>()

    override fun intercept(chain: Interceptor.Chain): Response {
        val waitMillis = synchronized(timestamps) {
            val now = System.currentTimeMillis()
            while (timestamps.isNotEmpty() && now - timestamps.first() >= periodMillis) {
                timestamps.removeFirst()
            }
            if (timestamps.size >= permits) {
                val oldest = timestamps.first()
                val sleepFor = (periodMillis - (now - oldest)).coerceAtLeast(1L)
                timestamps.addLast(now + sleepFor)
                sleepFor
            } else {
                timestamps.addLast(now)
                0L
            }
        }
        if (waitMillis > 0) {
            Thread.sleep(waitMillis)
        }
        return chain.proceed(chain.request())
    }
}

fun OkHttpClient.Builder.rateLimit(
    permits: Int,
    period: Long = 1,
    unit: TimeUnit = TimeUnit.SECONDS,
): OkHttpClient.Builder = addInterceptor(RateLimitInterceptor(permits, unit.toMillis(period)))

fun OkHttpClient.Builder.rateLimit(
    permits: Int,
    period: Duration,
): OkHttpClient.Builder = addInterceptor(RateLimitInterceptor(permits, period.inWholeMilliseconds))

fun OkHttpClient.Builder.rateLimitHost(
    url: String,
    permits: Int,
    period: Long = 1,
    unit: TimeUnit = TimeUnit.SECONDS,
): OkHttpClient.Builder = addInterceptor { chain ->
    if (chain.request().url.toString().startsWith(url)) {
        RateLimitInterceptor(permits, unit.toMillis(period)).intercept(chain)
    } else {
        chain.proceed(chain.request())
    }
}

fun OkHttpClient.Builder.rateLimitHost(
    url: String,
    permits: Int,
    period: Duration,
): OkHttpClient.Builder = rateLimitHost(url, permits, period.inWholeMilliseconds, TimeUnit.MILLISECONDS)
