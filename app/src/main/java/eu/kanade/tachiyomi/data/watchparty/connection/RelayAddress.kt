package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The address of a relay as it's saved and shared, or null when it isn't one the app can trust. */
fun relayAddress(text: String): String? {
    val written = text.trim().let { if ("://" in it) it else "https://$it" }
    val url = written.toHttpUrlOrNull() ?: return null
    // Without HTTPS, anyone in between could tell who is in which room.
    if (!url.isHttps && !BuildConfig.DEBUG) return null
    return url.newBuilder().encodedPath("/").query(null).fragment(null).username("").password("").build()
        .toString().trimEnd('/')
}

/**
 * The address of a relay in what someone wrote or pasted: with or without its protocol, with the path of one of its
 * pages, or in the middle of a sentence. Null when there is none.
 */
fun findRelayAddress(text: String): String? {
    val (protocol, host, port) = ADDRESS.findAll(text)
        .map(MatchResult::destructured)
        .find { (protocol, host) -> protocol.isNotEmpty() || '.' in host }
        ?: return null
    // Relays on the Internet have HTTPS. One being tested in the same network may not.
    val isUnprotected = protocol.lowercase() in UNPROTECTED && BuildConfig.DEBUG && LOCAL_HOST.matches(host)
    return relayAddress((if (isUnprotected) "http" else "https") + "://$host$port")
}

private val ADDRESS = Regex(
    """(?:(https?|wss?):/{1,2})?(?:[^\s/@]*@)?([\p{L}\p{N}_-]+(?:\.[\p{L}\p{N}_-]+)*)(:\d+)?""",
    RegexOption.IGNORE_CASE,
)
private val UNPROTECTED = setOf("http", "ws")
private val LOCAL_HOST = Regex("""localhost|[\d.]+""", RegexOption.IGNORE_CASE)
