package eu.kanade.tachiyomi.data.track.trakt

import okhttp3.Interceptor
import okhttp3.Response

class TraktInterceptor(
    private val clientId: String,
    private val tokenProvider: () -> String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val request = chain.request().newBuilder()
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId)
            .apply {
                if (token.isNotBlank()) {
                    header("Authorization", "Bearer $token")
                }
            }
            .build()
        return chain.proceed(request)
    }
}
