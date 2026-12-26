package eu.kanade.tachiyomi.data.track.shikimori

import okhttp3.Interceptor
import okhttp3.Response

class ShikimoriInterceptor(
    private val tokenProvider: () -> String,
    private val userAgent: String = "AnimetailDesktop",
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val request = chain.request().newBuilder()
            .header("User-Agent", userAgent)
            .apply {
                if (token.isNotBlank()) {
                    header("Authorization", "Bearer $token")
                }
            }
            .build()
        return chain.proceed(request)
    }
}
