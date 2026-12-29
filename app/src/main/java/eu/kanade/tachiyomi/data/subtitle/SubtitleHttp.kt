package eu.kanade.tachiyomi.data.subtitle

import eu.kanade.tachiyomi.network.await
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import tachiyomi.core.common.util.lang.withIOContext
import java.io.IOException
import java.security.KeyStore
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

private const val MAX_SUBTITLE_BYTES = 5L * 1024 * 1024

/**
 * A client for requests that carry the user's API keys and password. Unlike the app's client, which
 * it shares the connection pool and DNS settings of, it checks certificates, and neither logs nor
 * caches requests (one provider takes its key in the URL).
 */
internal fun OkHttpClient.forCredentials(): OkHttpClient {
    val trustManagers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        .apply { init(null as KeyStore?) }
        .trustManagers
    val sslContext = SSLContext.getInstance("TLS").apply { init(null, trustManagers, null) }
    return newBuilder()
        .apply {
            interceptors().clear()
            networkInterceptors().clear()
        }
        .sslSocketFactory(sslContext.socketFactory, trustManagers.filterIsInstance<X509TrustManager>().first())
        .cache(null)
        .cookieJar(CookieJar.NO_COOKIES)
        .build()
}

/** Runs [request], hiding the URL from the error since it can hold a key. */
internal suspend fun <T> OkHttpClient.fetch(request: Request, read: (Response) -> T): T = withIOContext {
    try {
        newCall(request).await().use(read)
    } catch (e: IOException) {
        throw SubtitleException(SubtitleException.Reason.UNAVAILABLE)
    } catch (e: IllegalArgumentException) {
        // Also a SerializationException: the answer isn't the JSON expected
        throw SubtitleException(SubtitleException.Reason.UNAVAILABLE)
    }
}

/** The JSON answer, which must be a [T]: some error pages are read as a JSON string otherwise. */
internal inline fun <reified T : JsonElement> Response.json(json: Json): T =
    json.parseToJsonElement(body.string()) as? T ?: throw SubtitleException(SubtitleException.Reason.UNAVAILABLE)

internal fun Response.subtitle(encoding: String?, language: String): DownloadedSubtitle {
    val source = body.source()
    if (source.request(MAX_SUBTITLE_BYTES + 1)) {
        throw SubtitleException(SubtitleException.Reason.UNREADABLE_FILE)
    }
    val text = SubtitleText.decode(source.readByteArray(), encoding, language)
    val format = SubtitleFormat.of(text) ?: throw SubtitleException(SubtitleException.Reason.UNREADABLE_FILE)
    return DownloadedSubtitle(text, format)
}

// The providers leave fields out, or set them to null or another type, so every field is optional

internal fun JsonElement?.objectOrNull(): JsonObject? = this as? JsonObject
internal fun JsonElement?.elements(): List<JsonElement> = (this as? JsonArray).orEmpty()
internal fun JsonObject?.string(key: String): String? =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
internal fun JsonObject?.int(key: String): Int? = (this?.get(key) as? JsonPrimitive)?.intOrNull
internal fun JsonObject?.flag(key: String): Boolean = (this?.get(key) as? JsonPrimitive)?.booleanOrNull == true
