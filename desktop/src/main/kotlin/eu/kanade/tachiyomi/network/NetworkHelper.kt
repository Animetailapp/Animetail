package eu.kanade.tachiyomi.network

import android.content.Context
import okhttp3.Cache
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.brotli.BrotliInterceptor
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DesktopCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val list = store.getOrPut(url.host) { mutableListOf() }
        synchronized(list) {
            cookies.forEach { incoming ->
                list.removeAll { it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path }
                list.add(incoming)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val results = mutableListOf<Cookie>()
        store.forEach { (_, list) ->
            synchronized(list) {
                list.removeAll { it.expiresAt < now }
                results.addAll(list.filter { it.matches(url) })
            }
        }
        return results
    }

    fun get(url: HttpUrl): List<Cookie> = loadForRequest(url)

    fun addAll(url: HttpUrl, cookies: List<Cookie>) = saveFromResponse(url, cookies)

    fun removeAll() = store.clear()
}

class NetworkHelper(
    context: Context,
    cacheDir: File = File(context.getCacheDir(), "network_cache"),
) {
    val cookieJar: DesktopCookieJar = DesktopCookieJar()

    val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(2, TimeUnit.MINUTES)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor(BrotliInterceptor)
        .addInterceptor { chain ->
            val req = chain.request()
            if (req.header("User-Agent") == null) {
                chain.proceed(
                    req.newBuilder()
                        .header("User-Agent", defaultUserAgentProvider())
                        .build(),
                )
            } else {
                chain.proceed(req)
            }
        }
        .cache(Cache(cacheDir.also { it.mkdirs() }, 20L * 1024 * 1024))
        .build()

    val cloudflareClient: OkHttpClient get() = client

    fun defaultUserAgentProvider(): String = DEFAULT_USER_AGENT

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
