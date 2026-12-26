package eu.kanade.tachiyomi.data.track.jellyfin

import okhttp3.Interceptor
import okhttp3.Response

class JellyfinInterceptor(
    private val apiKeyProvider: () -> String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val apiKey = apiKeyProvider()
        val request = chain.request().newBuilder()
            .apply {
                if (apiKey.isNotBlank()) {
                    header("X-Emby-Token", apiKey)
                }
            }
            .build()
        return chain.proceed(request)
    }
}
