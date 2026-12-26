package eu.kanade.tachiyomi.data.connections.discord.log

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.POST
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.network.jsonMime
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import logcat.LogPriority
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

private const val MAX_TITLE_LENGTH = 256
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val MAX_RETRY_SECONDS = 60.0

private val discordHosts = setOf("discord.com", "ptb.discord.com", "canary.discord.com", "discordapp.com")
private val webhookPath = Regex("""/api/(v\d+/)?webhooks/\d+/[\w-]+/?""")

/** The address of a Discord webhook, or null if [url] is anything else. */
internal fun discordWebhookUrl(url: String): HttpUrl? {
    return url.trim().toHttpUrlOrNull()
        ?.takeIf { it.isHttps && it.host in discordHosts && webhookPath.matches(it.encodedPath) }
}

/** A message with [title] and [text], and the cover if Discord can download it. It never mentions anyone. */
internal fun discordMessage(title: String, text: String, coverUrl: String?): JsonObject = buildJsonObject {
    putJsonArray("embeds") {
        addJsonObject {
            put("title", title.take(MAX_TITLE_LENGTH))
            put("description", text)
            coverUrl?.toHttpUrlOrNull()?.let { url ->
                putJsonObject("thumbnail") { put("url", url.toString()) }
            }
        }
    }
    putJsonObject("allowed_mentions") { putJsonArray("parse") {} }
}

@Inject
class DiscordWebhook(
    private val networkHelper: NetworkHelper,
    private val json: Json,
) {
    /** Anyone with the address can write in the channel, so it's kept out of the HTTP log. */
    private val client by lazy {
        networkHelper.client.newBuilder()
            .apply { networkInterceptors().removeAll { it is HttpLoggingInterceptor } }
            .build()
    }

    /**
     * Posts [message] and returns whether Discord accepted it, waiting once if it asks to slow down. The address is a
     * credential, so failures are logged without it.
     */
    suspend fun send(url: HttpUrl, message: JsonObject): Boolean {
        val body = json.encodeToString(JsonObject.serializer(), message)
        repeat(2) {
            val request = POST(url.toString(), body = body.toRequestBody(jsonMime))
            val retryAfter = try {
                client.newCall(request).await().use { response ->
                    if (response.isSuccessful) return true
                    logcat(LogPriority.WARN) { "Discord webhook answered ${response.code}" }
                    if (response.code != HTTP_TOO_MANY_REQUESTS) return false
                    response.header("Retry-After")?.toDoubleOrNull() ?: 1.0
                }
            } catch (e: IOException) {
                logcat(LogPriority.WARN) { "Couldn't reach the Discord webhook: ${e.javaClass.simpleName}" }
                return false
            }
            delay(retryAfter.coerceAtMost(MAX_RETRY_SECONDS).seconds)
        }
        return false
    }
}
