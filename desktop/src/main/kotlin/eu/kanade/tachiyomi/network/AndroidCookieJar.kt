package eu.kanade.tachiyomi.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe pure-JVM replacement for Android WebView-backed `AndroidCookieJar`.
 */
class AndroidCookieJar : CookieJar {

    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val host = url.host.lowercase()
        val list = store.computeIfAbsent(host) { mutableListOf() }
        synchronized(list) {
            val now = System.currentTimeMillis()
            list.removeAll { it.expiresAt < now }
            for (cookie in cookies) {
                list.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                if (cookie.expiresAt >= now) {
                    list.add(cookie)
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return get(url)
    }

    fun get(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val result = mutableListOf<Cookie>()
        for ((_, list) in store) {
            synchronized(list) {
                list.removeAll { it.expiresAt < now }
                for (cookie in list) {
                    if (cookie.matches(url)) {
                        result.add(cookie)
                    }
                }
            }
        }
        return result
    }

    fun remove(url: HttpUrl, cookieNames: List<String>? = null, maxAge: Int = -1): Int {
        var removed = 0
        for ((_, list) in store) {
            synchronized(list) {
                val iterator = list.iterator()
                while (iterator.hasNext()) {
                    val cookie = iterator.next()
                    val nameMatches = cookieNames == null || cookie.name in cookieNames
                    if (cookie.matches(url) && nameMatches) {
                        iterator.remove()
                        removed++
                    }
                }
            }
        }
        return removed
    }

    fun removeAll() {
        store.clear()
    }

    fun addAll(url: HttpUrl, cookies: List<Cookie>) {
        saveFromResponse(url, cookies)
    }
}
