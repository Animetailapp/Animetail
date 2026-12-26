package eu.kanade.tachiyomi.network.interceptor

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toDuration
import kotlin.time.toDurationUnit

/**
 * Desktop-adapted host-specific rate limit interceptor matching Android's
 * `SpecificHostRateLimitInterceptor` extension APIs.
 */
private class HostRateLimitInterceptor(
    private val host: String?,
    permits: Int,
    periodMillis: Long,
) : Interceptor {
    private val delegate = RateLimitInterceptor(permits, periodMillis)

    override fun intercept(chain: Interceptor.Chain): Response {
        val requestHost = chain.request().url.host
        return if (host == null || requestHost.equals(host, ignoreCase = true)) {
            delegate.intercept(chain)
        } else {
            chain.proceed(chain.request())
        }
    }
}

@Deprecated("Use the version with kotlin.time APIs instead.")
fun OkHttpClient.Builder.rateLimitHost(
    httpUrl: HttpUrl,
    permits: Int,
    period: Long = 1,
    unit: TimeUnit = TimeUnit.SECONDS,
) = addInterceptor(
    HostRateLimitInterceptor(httpUrl.host, permits, period.toDuration(unit.toDurationUnit()).inWholeMilliseconds),
)

@Suppress("UNUSED")
fun OkHttpClient.Builder.rateLimitHost(
    httpUrl: HttpUrl,
    permits: Int,
    period: Duration = 1.seconds,
) = addInterceptor(HostRateLimitInterceptor(httpUrl.host, permits, period.inWholeMilliseconds))
