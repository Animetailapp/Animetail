package eu.kanade.tachiyomi.network.interceptor

import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import logcat.LogPriority
import logcat.logcat
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.IOException
import java.util.concurrent.TimeUnit

/**
 * Pure-JVM desktop adaptation of Android `FlareSolverrInterceptor`, storing resolved
 * cookies directly in [AndroidCookieJar] instead of Android WebView `CookieManager`.
 */
class FlareSolverrInterceptor(
    private val preferences: NetworkPreferences,
    private val json: Json,
    private val clientProvider: () -> OkHttpClient,
    private val cookieJar: AndroidCookieJar,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        if (!preferences.enableFlareSolverr.get()) {
            return chain.proceed(originalRequest)
        }

        val originalResponse = chain.proceed(originalRequest)
        if (!originalResponse.isCloudflareChallenge()) {
            return originalResponse
        }

        logcat(TAG, LogPriority.INFO) { "Intercepting Cloudflare challenge: ${originalRequest.url}" }
        return try {
            originalResponse.close()
            val resolved = runBlocking {
                CFClearance.resolveWithFlareSolverr(
                    originalRequest = originalRequest,
                    client = clientProvider(),
                    cookieJar = cookieJar,
                    json = json,
                    flareSolverrUrl = preferences.flareSolverrUrl().get(),
                    flareSolverrTimeout = preferences.flareSolverrTimeout().get(),
                )
            }
            chain.proceed(resolved)
        } catch (e: Exception) {
            throw IOException(e)
        }
    }

    private fun Response.isCloudflareChallenge(): Boolean {
        if (code != 403 && code != 503) return false
        val server = header("Server").orEmpty()
        return header("cf-mitigated") == "challenge" || server.contains("cloudflare", ignoreCase = true)
    }

    object CFClearance {
        private val jsonMediaType = "application/json".toMediaType()
        private val mutex = Mutex()

        @Serializable
        data class FlareSolverCookie(val name: String, val value: String)

        @Serializable
        data class FlareSolverRequest(
            val cmd: String,
            val url: String,
            val maxTimeout: Int? = null,
            val session: List<String>? = null,
            @SerialName("session_ttl_minutes")
            val sessionTtlMinutes: Int? = null,
            val cookies: List<FlareSolverCookie>? = null,
            val returnOnlyCookies: Boolean? = null,
            val proxy: String? = null,
            val postData: String? = null,
        )

        @Serializable
        data class FlareSolverSolutionCookie(
            val name: String,
            val value: String,
            val domain: String,
            val path: String,
            val expires: Double? = null,
            val size: Int? = null,
            val httpOnly: Boolean = false,
            val secure: Boolean = false,
            val session: Boolean? = null,
            val sameSite: String = "Lax",
        )

        @Serializable
        data class FlareSolverSolution(
            val url: String,
            val status: Int,
            val headers: Map<String, String>? = null,
            val response: String? = null,
            val cookies: List<FlareSolverSolutionCookie> = emptyList(),
            val userAgent: String,
        )

        @Serializable
        data class FlareSolverResponse(
            val solution: FlareSolverSolution,
            val status: String,
            val message: String,
            val startTimestamp: Long = 0L,
            val endTimestamp: Long = 0L,
            val version: String = "",
        )

        suspend fun resolveWithFlareSolverr(
            originalRequest: Request,
            client: OkHttpClient,
            cookieJar: AndroidCookieJar,
            json: Json,
            flareSolverrUrl: String,
            flareSolverrTimeout: Int,
        ): Request {
            val timeoutMs = (flareSolverrTimeout + 10_000).toLong()
            val response = mutex.withLock {
                val payload = json.encodeToString(
                    FlareSolverRequest(
                        cmd = "request.get",
                        url = originalRequest.url.toString(),
                        cookies = cookieJar.get(originalRequest.url).map { FlareSolverCookie(it.name, it.value) },
                        returnOnlyCookies = true,
                        maxTimeout = flareSolverrTimeout,
                    ),
                )
                client.newBuilder()
                    .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                    .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                    .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                    .build()
                    .newCall(POST(url = flareSolverrUrl, body = payload.toRequestBody(jsonMediaType)))
                    .awaitSuccess()
                    .parseAs<FlareSolverResponse>(json)
            }

            if (response.solution.status !in 200..299) {
                throw CloudflareBypassException(response.message)
            }

            val parsedCookies = mutableListOf<Cookie>()
            for (c in response.solution.cookies) {
                val domain = c.domain.removePrefix(".")
                val url = "https://$domain".toHttpUrlOrNull() ?: continue
                val builder = Cookie.Builder()
                    .name(c.name)
                    .value(c.value)
                    .domain(domain)
                    .path(c.path.ifBlank { "/" })
                if (c.expires != null && c.expires > 0) {
                    builder.expiresAt((c.expires * 1000.0).toLong())
                }
                if (c.httpOnly) builder.httpOnly()
                if (c.secure) builder.secure()
                val cookie = builder.build()
                cookieJar.addAll(url, listOf(cookie))
                parsedCookies.add(cookie)
            }

            val cookieHeader = parsedCookies.joinToString("; ") { "${it.name}=${it.value}" }
            return originalRequest.newBuilder()
                .apply {
                    if (cookieHeader.isNotEmpty()) header("Cookie", cookieHeader)
                    if (response.solution.userAgent.isNotBlank()) header("User-Agent", response.solution.userAgent)
                }
                .build()
        }

        private class CloudflareBypassException(message: String) : Exception(message)
    }

    private companion object {
        const val TAG = "FlareSolverrInterceptor"
    }
}
