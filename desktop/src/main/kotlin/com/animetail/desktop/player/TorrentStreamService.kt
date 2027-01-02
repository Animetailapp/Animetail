package com.animetail.desktop.player

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.TorrentProxyMode
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.animesource.model.Video
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class TorrentServerConfig(
    val enabled: Boolean = false,
    val host: String = "http://127.0.0.1",
    val port: Int = 8090,
    val username: String = "",
    val password: String = "",
    val cacheSizeMb: Int = 64,
    val preloadEnabled: Boolean = true,
    val preloadPercent: Int = 5,
    val trackers: String = TorrentStreamService.DEFAULT_TRACKERS,
    val proxyMode: TorrentProxyMode = TorrentProxyMode.NONE,
    val proxyUrl: String = "",
) {
    val baseUrl: String
        get() {
            val rawHost = host.trim().ifBlank { "http://127.0.0.1" }.trimEnd('/')
            val withScheme = if (rawHost.startsWith("http://", ignoreCase = true) ||
                rawHost.startsWith("https://", ignoreCase = true)
            ) {
                rawHost
            } else {
                "http://$rawHost"
            }
            val safePort = port.coerceIn(1, 65535)
            // If host already explicitly includes a port after scheme, keep it
            val afterScheme = withScheme.substringAfter("://")
            return if (afterScheme.contains(":")) withScheme else "$withScheme:$safePort"
        }

    fun authHeader(): String? {
        if (username.isBlank() && password.isBlank()) return null
        return Credentials.basic(username, password)
    }

    fun parsedTrackers(): List<String> = trackers
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .distinct()
        .toList()

    fun isValidProxyUrl(): Boolean {
        val raw = proxyUrl.trim()
        if (raw.isEmpty()) return false
        return runCatching {
            val uri = URI(raw)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return@runCatching false
            val validScheme = scheme in setOf("http", "https", "socks4", "socks4a", "socks5", "socks5h")
            validScheme && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    companion object {
        fun fromSettings(settings: AppSettings): TorrentServerConfig = TorrentServerConfig(
            enabled = settings.torrentServerEnabled,
            host = settings.torrentServerHost,
            port = settings.torrentServerPort,
            username = settings.torrentServerUsername,
            password = settings.torrentServerPassword,
            cacheSizeMb = settings.torrentServerCacheSizeMb,
            preloadEnabled = settings.torrentServerPreloadEnabled,
            preloadPercent = settings.torrentServerPreloadPercent,
            trackers = settings.torrentTrackers.ifBlank { TorrentStreamService.DEFAULT_TRACKERS },
            proxyMode = settings.torrentProxyMode,
            proxyUrl = settings.torrentProxyUrl,
        )
    }
}

data class TorrentFileEntry(
    val id: Int,
    val path: String,
    val length: Long,
)

/**
 * TorrServer HTTP client for Desktop: matches Android's torrent streaming workflow
 * (connection test via `/echo`, magnet/.torrent add via `/torrents`, streamable HTTP URL via `/stream`).
 */
class TorrentStreamService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {
    private fun clientFor(config: TorrentServerConfig): OkHttpClient {
        if (config.proxyMode == TorrentProxyMode.NONE || !config.isValidProxyUrl()) {
            return client
        }
        val uri = runCatching { URI(config.proxyUrl.trim()) }.getOrNull() ?: return client
        val host = uri.host ?: return client
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        val defaultPort = if (scheme.startsWith("socks")) 1080 else 8080
        val port = if (uri.port > 0) uri.port else defaultPort
        val proxyType = if (scheme.startsWith("socks")) Proxy.Type.SOCKS else Proxy.Type.HTTP
        return client.newBuilder()
            .proxy(Proxy(proxyType, InetSocketAddress(host, port)))
            .build()
    }

    private val lastPushedSettings = ConcurrentHashMap<String, String>()

    /**
     * Pushes cache, preload, and proxy configuration to TorrServer's `/settings` endpoint.
     * Kept cleanly separate from [clientFor], which only proxies HTTP calls from Desktop to TorrServer.
     * Skips redundant pushes so TorrServer does not restart its BT client before every playback.
     */
    fun pushSettings(config: TorrentServerConfig, force: Boolean = false): Result<Unit> = runCatching {
        val payload = buildSettingsPayload(config)
        val signature = payload.toString()
        if (!force && lastPushedSettings[config.baseUrl] == signature) {
            return@runCatching
        }
        // Pick a verified bindable UDP port outside Windows Hyper-V excluded ranges (e.g. 50000+).
        val sets = payload.getJSONObject("sets")
        if (!sets.has("PeersListenPort")) {
            findBindableUdpPort()?.let { sets.put("PeersListenPort", it) }
        }
        val req = requestBuilder(config, "${config.baseUrl}/settings")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        clientFor(config).newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("TorrServer /settings HTTP ${resp.code}: ${resp.message}")
            }
        }
        lastPushedSettings[config.baseUrl] = signature
    }

    fun testConnection(config: TorrentServerConfig): Result<String> = runCatching {
        val req = requestBuilder(config, "${config.baseUrl}/echo").get().build()
        clientFor(config).newCall(req).execute().use { resp ->
            val body = resp.body.string().trim()
            if (!resp.isSuccessful) {
                error("HTTP ${resp.code}: ${body.ifBlank { resp.message }}")
            }
            body.ifBlank { "TorrServer OK" }
        }
    }

    fun resolveToStreamUrl(config: TorrentServerConfig, magnetOrTorrentUrl: String): Result<String> = runCatching {
        if (!config.enabled) {
            error(LocaleManager.trOrDefault("desktop_torrent_disabled", "Torrent/TorServer is disabled in Settings"))
        }
        val trimmed = magnetOrTorrentUrl.trim()
        if (!isTorrentUrl(trimmed)) return@runCatching trimmed

        val http = clientFor(config)
        if (config.proxyMode != TorrentProxyMode.NONE || config.cacheSizeMb > 0) {
            runCatching { pushSettings(config) }
        }
        val addPayload = JSONObject()
            .put("action", "add")
            .put("link", appendTrackersToMagnet(trimmed, config.parsedTrackers()))
            .put("save_to_db", false)
        val trackers = config.parsedTrackers()
        if (trackers.isNotEmpty()) {
            addPayload.put("trackers", JSONArray(trackers))
        }

        val addReq = requestBuilder(config, "${config.baseUrl}/torrents")
            .post(addPayload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        var infoJson: JSONObject? = null
        var lastError: Throwable? = null
        repeat(2) { attempt ->
            try {
                infoJson = http.newCall(addReq).execute().use { resp ->
                    val body = resp.body.string()
                    if (!resp.isSuccessful) {
                        error(
                            LocaleManager.trOrDefault(
                                "desktop_torrent_resolve_fail",
                                "TorrServer error (HTTP ${resp.code}): $body",
                            ),
                        )
                    }
                    JSONObject(body)
                }
                return@repeat
            } catch (err: Throwable) {
                lastError = err
                val isBtStarting = err.message?.contains("BT client not connected", ignoreCase = true) == true
                if (attempt == 0 && isBtStarting) {
                    Thread.sleep(1500L)
                } else {
                    throw err
                }
            }
        }
        val resolvedJson = infoJson ?: throw (lastError ?: IllegalStateException("TorrServer returned empty response"))

        val hash = resolvedJson.optString("hash").trim()
        require(hash.isNotBlank()) {
            LocaleManager.trOrDefault("desktop_torrent_resolve_fail", "TorrServer returned no torrent hash")
        }

        val files = parseFileStats(resolvedJson.optJSONArray("file_stats"))
        val bestFile = pickBestVideoFile(files)
        val fileIndex = bestFile?.id ?: 1
        val title = bestFile?.path?.substringAfterLast('/')?.ifBlank { resolvedJson.optString("title", "video.mp4") }
            ?: resolvedJson.optString("title", "video.mp4")

        val streamUrl = buildStreamUrl(config, hash = hash, index = fileIndex, title = title, play = true)

        if (config.preloadEnabled) {
            runCatching {
                val preloadUrl =
                    buildStreamUrl(config, hash = hash, index = fileIndex, title = title, play = false, preload = true)
                val preloadReq = requestBuilder(config, preloadUrl).get().build()
                http.newBuilder()
                    .readTimeout(3, TimeUnit.SECONDS)
                    .build()
                    .newCall(preloadReq).execute().close()
            }
        }

        streamUrl
    }

    fun resolveVideo(config: TorrentServerConfig, video: Video): Result<Video> {
        if (!isTorrentUrl(video.videoUrl)) return Result.success(video)
        return resolveToStreamUrl(config, video.videoUrl).map { resolvedUrl ->
            val headersBuilder = video.headers?.newBuilder() ?: okhttp3.Headers.Builder()
            config.authHeader()?.let { auth -> headersBuilder.set("Authorization", auth) }
            video.copy(
                videoUrl = resolvedUrl,
                headers = headersBuilder.build(),
            )
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val VIDEO_EXTENSIONS = setOf("mkv", "mp4", "avi", "webm", "mov", "m4v", "ts", "wmv", "flv")

        // Exact 1:1 default trackers from Android core/common/.../TorrentPreferences.kt
        val DEFAULT_TRACKERS: String = """http://nyaa.tracker.wf:7777/announce
http://anidex.moe:6969/announce
http://tracker.anirena.com:80/announce
udp://tracker.uw0.xyz:6969/announce
http://share.camoe.cn:8080/announce
http://t.nyaatracker.com:80/announce
udp://47.ip-51-68-199.eu:6969/announce
udp://9.rarbg.me:2940
udp://9.rarbg.to:2820
udp://exodus.desync.com:6969/announce
udp://explodie.org:6969/announce
udp://ipv4.tracker.harry.lu:80/announce
udp://open.stealth.si:80/announce
udp://opentor.org:2710/announce
udp://opentracker.i2p.rocks:6969/announce
udp://retracker.lanta-net.ru:2710/announce
udp://tracker.cyberia.is:6969/announce
udp://tracker.dler.org:6969/announce
udp://tracker.ds.is:6969/announce
udp://tracker.internetwarriors.net:1337
udp://tracker.openbittorrent.com:6969/announce
udp://tracker.opentrackr.org:1337/announce
udp://tracker.tiny-vps.com:6969/announce
udp://tracker.torrent.eu.org:451/announce
udp://valakas.rollo.dnsabr.com:2710/announce
udp://www.torrent.eu.org:451/announce"""

        fun buildSettingsPayload(config: TorrentServerConfig): JSONObject {
            val sets = JSONObject()
                .put("CacheSize", config.cacheSizeMb.coerceIn(16, 2048).toLong() * 1024L * 1024L)
                .put("PreloadCache", if (config.preloadEnabled) config.preloadPercent.coerceIn(1, 100) else 0)
                .put("UseDisk", false)
            if (config.proxyMode != TorrentProxyMode.NONE && config.isValidProxyUrl()) {
                sets.put("ProxyHosts", JSONArray(listOf("*")))
                sets.put("ProxyUrl", config.proxyUrl.trim())
                sets.put("ProxyMode", config.proxyMode.name.lowercase(Locale.ROOT))
            } else {
                sets.put("ProxyUrl", "")
                sets.put("ProxyMode", "none")
            }
            return JSONObject()
                .put("action", "set")
                .put("sets", sets)
        }

        fun appendTrackersToMagnet(url: String, trackers: List<String>): String {
            if (!url.trim().startsWith("magnet:", ignoreCase = true) || trackers.isEmpty()) return url
            val existing = url.lowercase(Locale.ROOT)
            val missing = trackers.filter { tr ->
                val enc = URLEncoder.encode(tr, StandardCharsets.UTF_8).lowercase(Locale.ROOT)
                !existing.contains(enc) && !existing.contains(tr.lowercase(Locale.ROOT))
            }
            if (missing.isEmpty()) return url
            return buildString {
                append(url)
                missing.forEach { tr ->
                    append("&tr=")
                    append(URLEncoder.encode(tr, StandardCharsets.UTF_8))
                }
            }
        }

        fun isTorrentUrl(url: String): Boolean {
            val trimmed = url.trim().lowercase(Locale.ROOT)
            return trimmed.startsWith("magnet:") ||
                trimmed.substringBefore('?').endsWith(".torrent")
        }

        fun buildStreamUrl(
            config: TorrentServerConfig,
            hash: String,
            index: Int = 1,
            title: String = "video.mp4",
            play: Boolean = true,
            preload: Boolean = false,
        ): String {
            val encodedTitle = URLEncoder.encode(title.ifBlank { "video.mp4" }, StandardCharsets.UTF_8)
                .replace("+", "%20")
            val encodedHash = URLEncoder.encode(hash.trim(), StandardCharsets.UTF_8)
            val flag = when {
                preload -> "preload"
                play -> "play"
                else -> "stat"
            }
            return "${config.baseUrl}/stream/$encodedTitle?link=$encodedHash&index=${index.coerceAtLeast(1)}&$flag"
        }

        internal fun parseFileStats(arr: JSONArray?): List<TorrentFileEntry> {
            if (arr == null) return emptyList()
            val out = mutableListOf<TorrentFileEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("id", i + 1)
                val path = obj.optString("path", "")
                val length = obj.optLong("length", 0L)
                out.add(TorrentFileEntry(id = id, path = path, length = length))
            }
            return out
        }

        internal fun pickBestVideoFile(files: List<TorrentFileEntry>): TorrentFileEntry? {
            if (files.isEmpty()) return null
            val videos = files.filter { file ->
                val ext = file.path.substringAfterLast('.', "").lowercase(Locale.ROOT)
                ext in VIDEO_EXTENSIONS
            }
            return (videos.ifEmpty { files }).maxByOrNull { it.length }
        }

        private fun requestBuilder(config: TorrentServerConfig, url: String): Request.Builder {
            val builder = Request.Builder().url(url)
            config.authHeader()?.let { builder.header("Authorization", it) }
            return builder
        }

        internal fun findBindableUdpPort(): Int? {
            for (port in 32768..49000) {
                val ok = runCatching {
                    DatagramSocket(port).use { true }
                }.getOrDefault(false)
                if (ok) return port
            }
            return null
        }
    }
}
