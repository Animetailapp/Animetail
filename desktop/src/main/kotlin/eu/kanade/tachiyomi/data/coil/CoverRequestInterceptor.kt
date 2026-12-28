package eu.kanade.tachiyomi.data.coil

import coil3.intercept.Interceptor
import coil3.request.ImageResult
import com.animetail.desktop.data.MediaEntry

class CoverRequestInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val enriched = if (request.data is MediaEntry) {
            request.newBuilder()
                .useBackground(true)
                .newDecoder(true)
                .build()
        } else {
            request
        }
        return chain.withRequest(enriched).proceed()
    }
}
