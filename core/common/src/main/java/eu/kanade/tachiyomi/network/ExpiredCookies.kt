package eu.kanade.tachiyomi.network

import okhttp3.HttpUrl

/**
 * Cookies that delete every cookie called [name] sent to [url].
 *
 * A cookie is only replaced by one with the same domain and path, and the cookie manager doesn't tell
 * which ones it was saved with, so this covers each domain and path that can reach [url].
 */
internal fun expiredCookies(url: HttpUrl, name: String, maxAge: Int): List<String> {
    val secure = if (url.isHttps) ";Secure" else ""
    return url.cookiePaths().flatMap { path ->
        val hostOnly = "$name=;Path=$path;Max-Age=$maxAge$secure"
        listOf(hostOnly) + url.cookieDomains().map { "$hostOnly;Domain=$it" }
    }
}

/** The host and its parent domains. The cookie manager ignores the public ones, such as `co.uk`. */
private fun HttpUrl.cookieDomains(): List<String> =
    generateSequence(host) { it.substringAfter('.') }
        .takeWhile { '.' in it }
        .toList()

/** Every folder of the path with and without its trailing slash, and the path itself. */
private fun HttpUrl.cookiePaths(): List<String> {
    val folders = encodedPath.indices.filter { encodedPath[it] == '/' }
    return folders.flatMap { listOf(encodedPath.substring(0, it), encodedPath.substring(0, it + 1)) }
        .plus(encodedPath)
        .filter { it.isNotEmpty() }
        .distinct()
}
