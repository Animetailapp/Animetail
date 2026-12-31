package eu.kanade.tachiyomi.ui.player.cache

import eu.kanade.tachiyomi.data.debrid.debridNotice
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/**
 * Sends the requests for the next parts of a video straight to where its link redirected the first one.
 *
 * A debrid link (Torrentio's `/resolve/`) asks the debrid service for the video each time it is opened.
 * Reading an episode in parts opened it once per part, until the service refused to answer.
 */
internal class RememberedRedirects : Interceptor {

    private val targets = object : LinkedHashMap<HttpUrl, HttpUrl>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<HttpUrl, HttpUrl>) = size > MAX_TARGETS
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        targetOf(request.url)?.let { target ->
            val response = try {
                chain.proceed(request.redirectedTo(target))
            } catch (e: IOException) {
                if (!chain.call().isCanceled()) forget(request.url, target)
                throw e
            }
            if (response.code !in EXPIRED_CODES) return response
            response.close()
            forget(request.url, target)
        }

        val response = chain.proceed(request)
        val target = response.request.url
        // Only files are read in parts. A playlist can redirect somewhere else each time
        if (response.code == PARTIAL_CONTENT && target != request.url && response.debridNotice() == null) {
            synchronized(targets) { targets[request.url] = target }
        }
        return response
    }

    private fun targetOf(url: HttpUrl): HttpUrl? = synchronized(targets) { targets[url] }

    private fun forget(url: HttpUrl, target: HttpUrl) {
        synchronized(targets) { targets.remove(url, target) }
    }

    /** Like OkHttp when it follows a redirect, doesn't give the credentials of one host to another. */
    private fun Request.redirectedTo(target: HttpUrl): Request {
        val sameServer = url.scheme == target.scheme && url.host == target.host && url.port == target.port
        return newBuilder().url(target).apply { if (!sameServer) removeHeader("Authorization") }.build()
    }

    private companion object {
        const val PARTIAL_CONTENT = 206
        const val MAX_TARGETS = 64
        val EXPIRED_CODES = setOf(401, 403, 404, 410)
    }
}
