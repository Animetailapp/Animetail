package eu.kanade.tachiyomi.data.track.hikka

import okhttp3.Interceptor
import okhttp3.Response

class HikkaInterceptor(
    private val tokenProvider: () -> String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val request = chain.request().newBuilder()
            .apply {
                if (token.isNotBlank()) {
                    header("Auth", token)
                }
            }
            .build()
        return chain.proceed(request)
    }
}
