package eu.kanade.tachiyomi.data.track.simkl

import okhttp3.Interceptor
import okhttp3.Response

class SimklInterceptor(
    private val clientId: String,
    private val tokenProvider: () -> String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val request = chain.request().newBuilder()
            .header("simkl-api-key", clientId)
            .apply {
                if (token.isNotBlank()) {
                    header("Authorization", "Bearer $token")
                }
            }
            .build()
        return chain.proceed(request)
    }
}
