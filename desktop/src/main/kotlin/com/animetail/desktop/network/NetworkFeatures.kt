package com.animetail.desktop.network

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.network.DesktopCookieJar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.dnsoverhttps.DnsOverHttps
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class FlareSolverrConfig(
    val enabled: Boolean,
    val url: String,
    val timeoutMs: Int,
)

class FlareSolverrInterceptor(
    private val configProvider: () -> FlareSolverrConfig,
    private val cookieJar: DesktopCookieJar,
    private val clientProvider: () -> OkHttpClient,
) : Interceptor {

    private val mutex = Mutex()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val config = configProvider()
        if (!config.enabled || config.url.isBlank()) {
            return chain.proceed(originalRequest)
        }

        val solverEndpoint = resolveFlareSolverrEndpoint(config.url)
        if (isSameEndpoint(originalRequest.url.toString(), solverEndpoint)) {
            return chain.proceed(originalRequest)
        }

        val response = chain.proceed(originalRequest)
        if (!isCloudflareChallenge(response)) {
            return response
        }

        val solved = runBlocking {
            mutex.withLock {
                // Skip solving again if a concurrent request already refreshed cf_clearance.
                val originalCookieHeader = originalRequest.header("Cookie").orEmpty()
                val latestCookies = cookieJar.get(originalRequest.url)
                val hasNewClearance = latestCookies.any { cookie ->
                    cookie.name == "cf_clearance" && !originalCookieHeader.contains("cf_clearance=${cookie.value}")
                }
                if (hasNewClearance) {
                    return@withLock SolveResult(userAgent = null, cookies = latestCookies)
                }

                solveChallenge(
                    targetUrl = originalRequest.url.toString(),
                    solverEndpoint = solverEndpoint,
                    timeoutMs = config.timeoutMs.coerceAtLeast(10_000),
                )
            }
        } ?: return response

        if (solved.cookies.isNotEmpty()) {
            cookieJar.addAll(originalRequest.url, solved.cookies)
        }

        val allCookies = cookieJar.get(originalRequest.url)
        val retryBuilder = originalRequest.newBuilder()
        if (!solved.userAgent.isNullOrBlank()) {
            retryBuilder.header("User-Agent", solved.userAgent)
        }
        if (allCookies.isNotEmpty()) {
            val cookieHeader = allCookies.joinToString("; ") { "${it.name}=${it.value}" }
            retryBuilder.header("Cookie", cookieHeader)
        }

        response.close()
        return chain.proceed(retryBuilder.build())
    }

    private fun isCloudflareChallenge(response: Response): Boolean {
        val mitigated = response.header("cf-mitigated")
        if (mitigated != null && mitigated.equals("challenge", ignoreCase = true)) {
            return true
        }
        if (response.code != 403 && response.code != 503) {
            return false
        }
        val server = response.header("Server").orEmpty()
        if (!server.contains("cloudflare", ignoreCase = true)) {
            return false
        }
        val bodySnippet = runCatching {
            response.peekBody(64L * 1024L).string()
        }.getOrDefault("")
        return bodySnippet.contains("cf-browser-verification", ignoreCase = true) ||
            bodySnippet.contains("challenge-platform", ignoreCase = true) ||
            bodySnippet.contains("Just a moment", ignoreCase = true)
    }

    private fun solveChallenge(
        targetUrl: String,
        solverEndpoint: String,
        timeoutMs: Int,
    ): SolveResult? {
        return runCatching {
            val payload = JSONObject()
                .put("cmd", "request.get")
                .put("url", targetUrl)
                .put("maxTimeout", timeoutMs)
                .toString()

            val callTimeoutMs = timeoutMs.toLong() + 15_000L
            val solverClient = clientProvider().newBuilder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
                .callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
                .build()

            val solverRequest = Request.Builder()
                .url(solverEndpoint)
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            solverClient.newCall(solverRequest).execute().use { solverResponse ->
                if (!solverResponse.isSuccessful) return null
                val rawBody = solverResponse.body.string()
                val json = JSONObject(rawBody)
                if (json.optString("status") != "ok") return null
                val solution = json.optJSONObject("solution") ?: return null
                val userAgent = solution.optString("userAgent").takeIf { it.isNotBlank() }
                val cookiesJson = solution.optJSONArray("cookies") ?: JSONArray()
                val fallbackHost = targetUrl.toHttpUrlOrNull()?.host.orEmpty()
                val parsedCookies = parseSolverCookies(cookiesJson, fallbackHost)
                SolveResult(userAgent = userAgent, cookies = parsedCookies)
            }
        }.getOrNull()
    }

    private fun parseSolverCookies(array: JSONArray, fallbackHost: String): List<Cookie> {
        val result = mutableListOf<Cookie>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name")
            val value = obj.optString("value")
            if (name.isBlank()) continue

            val rawDomain = obj.optString("domain").ifBlank { fallbackHost }
            val isHostOnly = !rawDomain.startsWith(".")
            val domain = rawDomain.removePrefix(".")
            if (domain.isBlank()) continue

            val path = obj.optString("path").ifBlank { "/" }
            val secure = obj.optBoolean("secure", false)
            val httpOnly = obj.optBoolean("httpOnly", false)
            val rawExpiry = when {
                obj.has("expires") && !obj.isNull("expires") -> obj.optDouble("expires", -1.0)
                obj.has("expiry") && !obj.isNull("expiry") -> obj.optDouble("expiry", -1.0)
                else -> -1.0
            }

            runCatching {
                val builder = Cookie.Builder()
                    .name(name)
                    .value(value)
                    .path(path)
                if (isHostOnly) {
                    builder.hostOnlyDomain(domain)
                } else {
                    builder.domain(domain)
                }
                if (secure) builder.secure()
                if (httpOnly) builder.httpOnly()
                if (rawExpiry > 0) {
                    val millis = if (rawExpiry < 10_000_000_000.0) {
                        (rawExpiry * 1000.0).toLong()
                    } else {
                        rawExpiry.toLong()
                    }
                    builder.expiresAt(millis)
                }
                result.add(builder.build())
            }
        }
        return result
    }

    private fun isSameEndpoint(requestUrl: String, solverEndpoint: String): Boolean {
        val reqHttp = requestUrl.toHttpUrlOrNull() ?: return false
        val solverHttp = solverEndpoint.toHttpUrlOrNull() ?: return false
        return reqHttp.scheme == solverHttp.scheme &&
            reqHttp.host.equals(solverHttp.host, ignoreCase = true) &&
            reqHttp.port == solverHttp.port &&
            reqHttp.encodedPath.startsWith(solverHttp.encodedPath.trimEnd('/'))
    }

    private data class SolveResult(
        val userAgent: String?,
        val cookies: List<Cookie>,
    )

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        internal fun resolveFlareSolverrEndpoint(rawUrl: String): String {
            val trimmed = rawUrl.trim().trimEnd('/')
            val parsed = trimmed.toHttpUrlOrNull() ?: return trimmed
            return if (parsed.encodedPath.isBlank() || parsed.encodedPath == "/") {
                "$trimmed/v1"
            } else {
                trimmed
            }
        }
    }
}

suspend fun testFlareSolverr(url: String, client: OkHttpClient): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val trimmed = url.trim().trimEnd('/')
        require(trimmed.isNotBlank()) {
            LocaleManager.trOrDefault("desktop_err_flaresolverr_empty", "FlareSolverr URL is empty.")
        }
        val parsed = trimmed.toHttpUrlOrNull()
            ?: throw IllegalArgumentException(
                LocaleManager.trOrDefault("desktop_err_invalid_url", "Invalid URL: %s", trimmed),
            )
        require(parsed.scheme == "http" || parsed.scheme == "https") {
            LocaleManager.trOrDefault("desktop_err_url_scheme", "URL must start with http:// or https://")
        }

        val probeClient = client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()

        val rootUrl = "${parsed.scheme}://${parsed.host}:${parsed.port}"
        val rootProbe = runCatching {
            val req = Request.Builder().url(rootUrl).get().build()
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body.string()
                val json = JSONObject(body)
                val msg = json.optString("msg").ifBlank { "OK" }
                val version = json.optString("version")
                if (version.isNotBlank()) "FlareSolverr $version — $msg" else msg
            }
        }
        if (rootProbe.isSuccess) return@runCatching rootProbe.getOrThrow()

        val v1Url = FlareSolverrInterceptor.resolveFlareSolverrEndpoint(trimmed)
        val payload = JSONObject().put("cmd", "sessions.list").toString()
        val req = Request.Builder()
            .url(v1Url)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        probeClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault("desktop_err_http", "FlareSolverr HTTP %d", resp.code),
                )
            }
            val body = resp.body.string()
            val json = JSONObject(body)
            val status = json.optString("status", "ok")
            val message = json.optString("message").ifBlank {
                LocaleManager.trOrDefault("cast_device_connected", "Connected")
            }
            val version = json.optString("version")
            when {
                version.isNotBlank() -> "FlareSolverr $version ($status) — $message"
                else -> "FlareSolverr ($status) — $message"
            }
        }
    }
}

enum class DataSaverKind {
    NONE,
    BANDWIDTH_HERO,
    WSRV_NL,
    RESMUSH_IT,
}

class DataSaverService(
    private val client: OkHttpClient,
) {
    fun transformUrl(
        originalUrl: String,
        mode: DataSaverKind,
        serverUrl: String = "",
        quality: Int = 80,
        grayscale: Boolean = false,
    ): String {
        if (originalUrl.isBlank() || mode == DataSaverKind.NONE) return originalUrl
        if (!originalUrl.startsWith("http://", ignoreCase = true) &&
            !originalUrl.startsWith("https://", ignoreCase = true)
        ) {
            return originalUrl
        }

        val clampedQuality = quality.coerceIn(1, 100)
        val encoded = URLEncoder.encode(originalUrl, Charsets.UTF_8)

        return when (mode) {
            DataSaverKind.NONE -> originalUrl

            DataSaverKind.BANDWIDTH_HERO -> {
                val base = serverUrl.trim().trimEnd('/')
                if (base.isBlank()) {
                    originalUrl
                } else {
                    val bw = if (grayscale) 1 else 0
                    "$base/?jpg=0&l=$clampedQuality&bw=$bw&url=$encoded"
                }
            }

            DataSaverKind.WSRV_NL -> {
                "https://wsrv.nl/?url=$encoded&output=webp&q=$clampedQuality&n=-1"
            }

            DataSaverKind.RESMUSH_IT -> {
                resolveResmushIt(originalUrl, encoded, clampedQuality)
            }
        }
    }

    private fun resolveResmushIt(originalUrl: String, encodedUrl: String, quality: Int): String {
        return runCatching {
            val apiUrl = "http://api.resmush.it/ws.php?img=$encodedUrl&qlty=$quality"
            val request = Request.Builder().url(apiUrl).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return originalUrl
                val body = response.body.string()
                val json = JSONObject(body)
                if (json.has("error") && json.optInt("error", 0) != 0) {
                    return originalUrl
                }
                json.optString("dest").takeIf { it.isNotBlank() } ?: originalUrl
            }
        }.getOrDefault(originalUrl)
    }
}

object DohHelper {
    fun buildDohDns(
        providerName: String,
        bootstrapClient: OkHttpClient,
        customUrl: String = "",
        customBootstrap: String = "",
    ): Dns? {
        val normalized = providerName.trim().uppercase()
        val config = when (normalized) {
            "CUSTOM" -> {
                val cleaned = customUrl.trim()
                if (!cleaned.startsWith("https://", ignoreCase = true)) return null
                val ips = customBootstrap.split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                DohProviderConfig(url = cleaned, bootstrapIps = ips)
            }

            "CLOUDFLARE" -> DohProviderConfig(
                url = "https://cloudflare-dns.com/dns-query",
                bootstrapIps = listOf(
                    "162.159.36.1",
                    "162.159.46.1",
                    "1.1.1.1",
                    "1.0.0.1",
                    "2606:4700:4700::1111",
                    "2606:4700:4700::1001",
                ),
            )

            "GOOGLE" -> DohProviderConfig(
                url = "https://dns.google/dns-query",
                bootstrapIps = listOf(
                    "8.8.4.4",
                    "8.8.8.8",
                    "2001:4860:4860::8888",
                    "2001:4860:4860::8844",
                ),
            )

            "ADGUARD" -> DohProviderConfig(
                url = "https://dns-unfiltered.adguard.com/dns-query",
                bootstrapIps = listOf(
                    "94.140.14.140",
                    "94.140.14.141",
                    "2a10:50c0::1:ff",
                    "2a10:50c0::2:ff",
                ),
            )

            "QUAD9" -> DohProviderConfig(
                url = "https://dns.quad9.net/dns-query",
                bootstrapIps = listOf(
                    "9.9.9.9",
                    "149.112.112.112",
                    "2620:fe::fe",
                    "2620:fe::9",
                ),
            )

            "MULLVAD" -> DohProviderConfig(
                url = "https://dns.mullvad.net/dns-query",
                bootstrapIps = listOf(
                    "194.242.2.2",
                    "2a07:e340::2",
                ),
            )

            "CONTROLD" -> DohProviderConfig(
                url = "https://freedns.controld.com/p0",
                bootstrapIps = listOf(
                    "76.76.2.0",
                    "76.76.10.0",
                    "2606:1a40::",
                    "2606:1a40:1::",
                ),
            )

            else -> return null
        }

        val hosts = config.bootstrapIps.mapNotNull { ip ->
            runCatching { InetAddress.getByName(ip) }.getOrNull()
        }

        return DnsOverHttps.Builder()
            .client(bootstrapClient)
            .url(config.url.toHttpUrl())
            .bootstrapDnsHosts(hosts)
            .build()
    }

    private data class DohProviderConfig(
        val url: String,
        val bootstrapIps: List<String>,
    )
}

object LibraryCsvExporter {
    private const val HEADER = "Title,Type,Source,Status,Author,Artist,Genres,Total,UnreadOrUnseen"

    fun exportCsv(
        entries: List<MediaEntry>,
        targetFile: File,
        sourceNameResolver: (MediaEntry) -> String,
    ): Int {
        targetFile.parentFile?.mkdirs()
        targetFile.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(HEADER)
            writer.write("\r\n")
            entries.forEach { entry ->
                val row = listOf(
                    entry.title,
                    entry.mediaType.name,
                    sourceNameResolver(entry),
                    MediaStatus.label(entry.status),
                    entry.author.orEmpty(),
                    entry.artist.orEmpty(),
                    entry.genres.joinToString("; "),
                    entry.totalCount.toString(),
                    entry.unreadOrUnseenCount.toString(),
                ).joinToString(",") { escapeCsvField(it) }
                writer.write(row)
                writer.write("\r\n")
            }
        }
        return entries.size
    }

    private fun escapeCsvField(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\r') ||
            value.contains('\n')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}

class AutoBackupScheduler(
    private val scope: CoroutineScope,
    private val backupsDir: File,
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
) {
    private val autoDir: File = File(backupsDir, "auto")
    private val maxBackups: Int = 4
    private val formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
    private val lock = Any()

    @Volatile
    private var job: Job? = null

    fun start(intervalHoursProvider: () -> Int) {
        synchronized(lock) {
            job?.cancel()
            job = scope.launch(Dispatchers.IO) {
                while (isActive) {
                    val intervalHours = intervalHoursProvider()
                    if (intervalHours <= 0) {
                        delay(DISABLED_POLL_MS)
                        continue
                    }

                    val intervalMs = intervalHours.toLong() * 3_600_000L
                    val latestModified = listAutoBackups().firstOrNull()?.lastModified() ?: 0L
                    val elapsedMs = System.currentTimeMillis() - latestModified

                    if (latestModified == 0L || elapsedMs >= intervalMs) {
                        try {
                            runBackupNow()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Keep scheduler alive across transient I/O errors.
                        }
                        delay(minOf(intervalMs, RECHECK_INTERVAL_MS))
                    } else {
                        val remainingMs = (intervalMs - elapsedMs).coerceAtLeast(MIN_WAIT_MS)
                        delay(minOf(remainingMs, RECHECK_INTERVAL_MS))
                    }
                }
            }
        }
    }

    fun runBackupNow(): File {
        autoDir.mkdirs()
        val timestamp = LocalDateTime.now().format(formatter)
        val targetFile = File(autoDir, "animetail_$timestamp.tachibk")
        val tempFile = File(autoDir, "${targetFile.name}.tmp")
        BackupManager.exportBackup(tempFile, sqlDelight, extrasStore)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        pruneOldBackups()
        return targetFile
    }

    fun listAutoBackups(): List<File> {
        if (!autoDir.exists()) return emptyList()
        return autoDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("tachibk", ignoreCase = true) }
            ?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            .orEmpty()
    }

    fun stop() {
        synchronized(lock) {
            job?.cancel()
            job = null
        }
    }

    private fun pruneOldBackups() {
        val backups = listAutoBackups()
        if (backups.size <= maxBackups) return
        backups.drop(maxBackups).forEach { file ->
            runCatching { file.delete() }
        }
    }

    companion object {
        private const val DISABLED_POLL_MS = 60_000L
        private const val RECHECK_INTERVAL_MS = 15L * 60_000L
        private const val MIN_WAIT_MS = 5_000L
    }
}

data class SyncYomiConfig(
    val hostUrl: String,
    val apiKey: String,
    val deviceId: String,
    val deviceName: String,
)

data class SyncResult(
    val pulled: Boolean,
    val pushed: Boolean,
    val message: String,
)

class SyncYomiClient(
    private val client: OkHttpClient,
) {
    suspend fun syncNow(
        config: SyncYomiConfig,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore? = null,
        tempDir: File,
    ): Result<SyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val host = config.hostUrl.trim().trimEnd('/')
            require(host.isNotBlank()) {
                LocaleManager.trOrDefault("desktop_err_syncyomi_host_empty", "SyncYomi host is empty.")
            }
            require(config.apiKey.isNotBlank()) {
                LocaleManager.trOrDefault("desktop_err_syncyomi_key_empty", "SyncYomi API key is empty.")
            }
            val endpoint = "$host/api/sync/content"
            tempDir.mkdirs()

            val pullFile = File(tempDir, "syncyomi_pull_${System.nanoTime()}.tachibk")
            val pushFile = File(tempDir, "syncyomi_push_${System.nanoTime()}.tachibk")

            try {
                var pulled = false
                var etag: String? = null

                val getRequest = Request.Builder()
                    .url(endpoint)
                    .get()
                    .applySyncHeaders(config)
                    .build()

                client.newCall(getRequest).execute().use { response ->
                    etag = response.header("ETag")
                    when {
                        response.code == 200 -> {
                            val bytes = response.body.bytes()
                            if (bytes.isNotEmpty()) {
                                pullFile.writeBytes(bytes)
                                BackupManager.importBackup(pullFile, sqlDelight, extrasStore)
                                pulled = true
                            }
                        }

                        response.code == 204 || response.code == 404 -> {
                            pulled = false
                        }

                        else -> {
                            throw IOException(
                                LocaleManager.trOrDefault("desktop_err_http", "SyncYomi GET HTTP %d", response.code),
                            )
                        }
                    }
                }

                BackupManager.exportBackup(pushFile, sqlDelight, extrasStore)
                val pushBytes = pushFile.readBytes()
                val putBuilder = Request.Builder()
                    .url(endpoint)
                    .put(pushBytes.toRequestBody(OCTET_STREAM_MEDIA_TYPE))
                    .applySyncHeaders(config)
                if (!etag.isNullOrBlank()) {
                    putBuilder.header("If-Match", etag)
                }

                val pushed: Boolean
                client.newCall(putBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException(
                            LocaleManager.trOrDefault("desktop_err_http", "SyncYomi PUT HTTP %d", response.code),
                        )
                    }
                    pushed = true
                }

                val message = when {
                    pulled && pushed -> LocaleManager.trOrDefault(
                        "desktop_sync_completed_both",
                        "Sync completed (downloaded and uploaded).",
                    )

                    pushed -> LocaleManager.trOrDefault(
                        "desktop_sync_completed_push",
                        "Library uploaded to SyncYomi successfully.",
                    )

                    else -> LocaleManager.trOrDefault("desktop_sync_completed", "Sync completed.")
                }
                SyncResult(pulled = pulled, pushed = pushed, message = message)
            } finally {
                runCatching { pullFile.delete() }
                runCatching { pushFile.delete() }
            }
        }
    }

    private fun Request.Builder.applySyncHeaders(config: SyncYomiConfig): Request.Builder = apply {
        header("X-API-Token", config.apiKey.trim())
        header("X-Device-ID", config.deviceId)
        header("X-Device-Name", config.deviceName)
        header("X-App-Name", APP_NAME)
        header("X-App-Version", APP_VERSION)
    }

    companion object {
        private const val APP_NAME = "Animetail"
        private const val APP_VERSION = "0.21.2"
        private val OCTET_STREAM_MEDIA_TYPE = "application/octet-stream".toMediaType()
    }
}
