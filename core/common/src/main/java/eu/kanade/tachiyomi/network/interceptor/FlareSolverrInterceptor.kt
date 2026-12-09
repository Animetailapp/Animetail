package eu.kanade.tachiyomi.network.interceptor

import android.webkit.CookieManager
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
import kotlinx.serialization.json.Json
import logcat.LogPriority
import logcat.logcat
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class FlareSolverrInterceptor(
    private val preferences: NetworkPreferences,
    private val json: Json,
    private val clientProvider: () -> OkHttpClient,
    private val cookieJar: AndroidCookieJar,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // FlareSolverr is disabled, so just proceed with the request.
        if (!preferences.enableFlareSolverr.get()) {
            return chain.proceed(originalRequest)
        }

        val originalResponse = chain.proceed(originalRequest)

        // Only a challenge page: a host behind Cloudflare also answers 403 when it refuses a request
        // itself (an expired link, one download at a time), and FlareSolverr can't change that
        if (!originalResponse.isCloudflareChallenge()) {
            return originalResponse
        }

        val flareSolverTag = "FlareSolverrInterceptor"
        logcat(LogPriority.INFO, flareSolverTag, { "Intercepting request: ${originalRequest.url}" })

        return try {
            originalResponse.close()

            val request =
                runBlocking {
                    CFClearance.resolveWithFlareSolverr(
                        originalRequest = originalRequest,
                        client = clientProvider(),
                        cookieJar = cookieJar,
                        json = json,
                        flareSolverrUrl = preferences.flareSolverrUrl().get(),
                        flareSolverrTimeout = preferences.flareSolverrTimeout().get(),
                    )
                }

            chain.proceed(request)
        } catch (e: Exception) {
            // Because OkHttp's enqueue only handles IOExceptions, wrap the exception so that
            // we don't crash the entire app
            throw IOException(e)
        }
    }

    object CFClearance {
        private val jsonMediaType = "application/json".toMediaType()
        private val mutex = Mutex()

        @Serializable
        data class FlareSolverCookie(
            val name: String,
            val value: String,
        )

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
            val postData: String? = null, // only used with cmd 'request.post'
        )

        @Serializable
        data class FlareSolverSolutionCookie(
            val name: String,
            val value: String,
            val domain: String,
            val path: String,
            val expires: Double? = null,
            val size: Int? = null,
            val httpOnly: Boolean,
            val secure: Boolean,
            val session: Boolean? = null,
            val sameSite: String,
        )

        @Serializable
        data class FlareSolverSolution(
            val url: String,
            val status: Int,
            val headers: Map<String, String>? = null,
            val response: String? = null,
            val cookies: List<FlareSolverSolutionCookie>,
            val userAgent: String,
        )

        @Serializable
        data class FlareSolverResponse(
            val solution: FlareSolverSolution,
            val status: String,
            val message: String,
            val startTimestamp: Long,
            val endTimestamp: Long,
            val version: String,
        )

        suspend fun resolveWithFlareSolverr(
            originalRequest: Request,
            client: OkHttpClient,
            cookieJar: AndroidCookieJar,
            json: Json,
            flareSolverrUrl: String,
            flareSolverrTimeout: Int,
            cookieManager: CookieManager = CookieManager.getInstance(),
        ): Request {
            val flareSolverTag = "FlareSolverr"

            logcat(LogPriority.INFO, flareSolverTag, { "Requesting challenge solution for ${originalRequest.url}" })

            val flareSolverResponse =
                with(json) {
                    mutex.withLock {
                        client.newBuilder()
                            .readTimeout(
                                (flareSolverrTimeout + 10000).toLong(),
                                java.util.concurrent.TimeUnit.MILLISECONDS,
                            )
                            .writeTimeout(
                                (flareSolverrTimeout + 10000).toLong(),
                                java.util.concurrent.TimeUnit.MILLISECONDS,
                            )
                            .connectTimeout(
                                (flareSolverrTimeout + 10000).toLong(),
                                java.util.concurrent.TimeUnit.MILLISECONDS,
                            )
                            .build()
                            .newCall(
                                POST(
                                    url = flareSolverrUrl,
                                    body =
                                    Json.encodeToString(
                                        FlareSolverRequest(
                                            "request.get",
                                            originalRequest.url.toString(),
                                            cookies =
                                            cookieJar.get(originalRequest.url).map {
                                                FlareSolverCookie(it.name, it.value)
                                            },
                                            returnOnlyCookies = true,
                                            maxTimeout = flareSolverrTimeout,
                                        ),
                                    ).toRequestBody(jsonMediaType),
                                ),
                            ).awaitSuccess().parseAs<FlareSolverResponse>()
                    }
                }

            if (flareSolverResponse.solution.status in 200..299) {
                logcat(
                    LogPriority.INFO,
                    flareSolverTag,
                    { "Received challenge solution for ${originalRequest.url}" },
                )
                logcat(
                    LogPriority.INFO,
                    flareSolverTag,
                    {
                        "Received cookies from FlareSolverr\n" +
                            flareSolverResponse.solution.cookies.joinToString("; ")
                    },
                )

                flareSolverResponse.solution.cookies.forEach { cookie ->
                    logcat(LogPriority.INFO, flareSolverTag, { "Creating cookie for ${cookie.name}" })
                    try {
                        val domain = cookie.domain.removePrefix(".")
                        val cookieString = buildCookieString(cookie, domain)
                        logcat(
                            LogPriority.INFO,
                            flareSolverTag,
                            { "Adding cookie string to CookieManager: $cookieString" },
                        )
                        cookieManager.setCookie("https://$domain", cookieString)
                    } catch (e: Exception) {
                        logcat(LogPriority.ERROR, flareSolverTag, { "Error creating cookie for ${cookie.name} $e" })
                        throw e
                    }
                }

                // Verify if the cookies are set correctly
                val allCookies = flareSolverResponse.solution.cookies.mapNotNull { cookie ->
                    val domain = cookie.domain.removePrefix(".")
                    val setCookie = cookieManager.getCookie("https://$domain")
                    logcat(LogPriority.INFO, flareSolverTag, { "Set cookies in CookieManager for $domain: $setCookie" })
                    setCookie
                }.joinToString("; ")

                logcat(
                    LogPriority.INFO,
                    flareSolverTag,
                    { "Final cookies\n$allCookies ans user agent: ${flareSolverResponse.solution.userAgent}" },
                )
                return originalRequest.newBuilder()
                    .header("Cookie", allCookies)
                    .header("User-Agent", flareSolverResponse.solution.userAgent)
                    .build()
            } else {
                logcat(
                    LogPriority.ERROR,
                    flareSolverTag,
                    { "Failed to solve challenge: ${flareSolverResponse.message}" },
                )
                throw CloudflareBypassException()
            }
        }

        private fun buildCookieString(cookie: FlareSolverSolutionCookie, domain: String): String {
            val formatter = DateTimeFormatter.RFC_1123_DATE_TIME
            val expires = if (cookie.expires != null && cookie.expires > 0) {
                ZonedDateTime.now().plusSeconds(cookie.expires.toLong()).format(formatter)
            } else {
                "Fri, 31 Dec 9999 23:59:59 GMT"
            }

            return StringBuilder().apply {
                append("${cookie.name}=${cookie.value}; Domain=$domain; Path=${cookie.path}; Expires=$expires;")
                if (cookie.httpOnly) append(" HttpOnly;")
                if (cookie.secure) append(" Secure;")
            }.toString()
        }

        private class CloudflareBypassException : Exception()
    }
}
