package eu.kanade.tachiyomi.data.torrent.service

import aniyomi.core.common.torrent.DisabledTorrServerException
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import logcat.LogPriority
import logcat.LogcatBridge
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.util.Locale

/**
 * Desktop bridge managing the local TorrServer process lifecycle (auto-download, start, stop)
 * and delegating HTTP configuration/stream resolution to [TorrentStreamService].
 */
class TorrentServerService(
    val streamService: TorrentStreamService,
) {
    fun testConnection(config: TorrentServerConfig): Result<String> = streamService.testConnection(config)

    fun pushSettings(config: TorrentServerConfig): Result<Unit> = streamService.pushSettings(config)

    fun resolveToStreamUrl(config: TorrentServerConfig, magnetOrTorrentUrl: String): Result<String> =
        streamService.resolveToStreamUrl(config, magnetOrTorrentUrl)

    companion object {
        private const val RELEASE_BASE_URL =
            "https://github.com/YouROK/TorrServer/releases/latest/download/"
        private const val MIN_BINARY_BYTES = 1_000_000L
        private const val START_TIMEOUT_MS = 20_000L
        private const val POLL_INTERVAL_MS = 400L

        @Volatile
        private var configuredPaths: AppPaths? = null

        @Volatile
        private var managedProcess: Process? = null

        @Volatile
        private var managedPort: Int = -1

        @Volatile
        private var shutdownHookRegistered = false

        private val lock = Any()

        fun configure(paths: AppPaths) {
            configuredPaths = paths
        }

        fun ensureRunning(
            config: TorrentServerConfig,
            streamService: TorrentStreamService = TorrentStreamService(),
            onStatus: ((String) -> Unit)? = null,
        ): Result<Unit> = runCatching {
            if (!config.enabled) {
                throw DisabledTorrServerException()
            }
            if (streamService.testConnection(config).isSuccess) {
                return@runCatching
            }
            if (!isLocalHost(config.host)) {
                error("TorrServer unreachable at ${config.baseUrl}")
            }
            val paths = configuredPaths
                ?: error("TorrServer paths not configured")
            val port = config.port.coerceIn(1, 65535)

            synchronized(lock) {
                if (streamService.testConnection(config).isSuccess) {
                    return@runCatching
                }
                val binDir = File(paths.rootDir, "bin").apply { mkdirs() }
                val assetName = resolveAssetName()
                val binFile = File(binDir, assetName)
                if (!binFile.exists() || binFile.length() < MIN_BINARY_BYTES) {
                    onStatus?.invoke("Downloading TorrServer…")
                    LogcatBridge.emit(LogPriority.INFO, "TorrServer", "Downloading $assetName…")
                    downloadBinary(assetName, binFile)
                }

                if (managedProcess?.isAlive == true && managedPort != port) {
                    stopInternal()
                }
                if (managedProcess?.isAlive != true) {
                    onStatus?.invoke("Starting TorrServer…")
                    val dataDir = File(paths.rootDir, "torrserver").apply { mkdirs() }
                    val logFile = File(paths.logsDir.apply { mkdirs() }, "torrserver.log")
                    val pb = ProcessBuilder(
                        binFile.absolutePath,
                        "--port",
                        port.toString(),
                        "--path",
                        dataDir.absolutePath,
                    )
                        .directory(dataDir)
                        .redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.appendTo(logFile))
                    managedProcess = pb.start()
                    managedPort = port
                    registerShutdownHookOnce()
                    LogcatBridge.emit(LogPriority.INFO, "TorrServer", "Started $assetName on port $port")
                }

                val deadline = System.currentTimeMillis() + START_TIMEOUT_MS
                while (System.currentTimeMillis() < deadline) {
                    if (streamService.testConnection(config).isSuccess) {
                        runCatching { streamService.pushSettings(config) }
                        return@runCatching
                    }
                    if (managedProcess?.isAlive == false) {
                        val exit = managedProcess?.exitValue() ?: -1
                        error("TorrServer exited with code $exit (see torrserver.log)")
                    }
                    Thread.sleep(POLL_INTERVAL_MS)
                }
                error("TorrServer did not respond on ${config.baseUrl} within ${START_TIMEOUT_MS / 1000}s")
            }
        }

        fun stop() {
            synchronized(lock) {
                stopInternal()
            }
        }

        private fun stopInternal() {
            val proc = managedProcess
            managedProcess = null
            managedPort = -1
            if (proc != null && proc.isAlive) {
                runCatching { proc.destroy() }
                runCatching {
                    if (!proc.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
                        proc.destroyForcibly()
                    }
                }
                LogcatBridge.emit(LogPriority.INFO, "TorrServer", "Stopped managed TorrServer")
            }
        }

        private fun registerShutdownHookOnce() {
            if (shutdownHookRegistered) return
            shutdownHookRegistered = true
            runCatching {
                Runtime.getRuntime().addShutdownHook(Thread({ stop() }, "torrserver-shutdown"))
            }
        }

        fun isLocalHost(host: String): Boolean {
            val raw = host.trim().lowercase(Locale.ROOT)
            if (raw.isEmpty()) return true
            val withScheme = if (raw.contains("://")) raw else "http://$raw"
            val parsedHost = runCatching { URI(withScheme).host }.getOrNull()?.lowercase(Locale.ROOT)
                ?: raw.substringAfter("://").substringBefore(':').substringBefore('/')
            return parsedHost in setOf("127.0.0.1", "localhost", "::1", "[::1]")
        }

        fun resolveAssetName(): String {
            val os = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
            val arch = System.getProperty("os.arch").orEmpty().lowercase(Locale.ROOT)
            val isArm = arch.contains("aarch64") || arch.contains("arm64")
            return when {
                os.contains("win") -> if (isArm) "TorrServer-windows-arm64.exe" else "TorrServer-windows-amd64.exe"

                os.contains("mac") || os.contains("darwin") ->
                    if (isArm) "TorrServer-darwin-arm64" else "TorrServer-darwin-amd64"

                else -> if (isArm) "TorrServer-linux-arm64" else "TorrServer-linux-amd64"
            }
        }

        private fun downloadBinary(assetName: String, target: File) {
            val url = "$RELEASE_BASE_URL$assetName"
            val part = File(target.parentFile, "${target.name}.part")
            val conn = URI(url).toURL().openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 15_000
            conn.readTimeout = 120_000
            conn.setRequestProperty("User-Agent", "Animetail-Desktop")
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Failed to download TorrServer (HTTP $code): $url")
                }
                conn.inputStream.use { input ->
                    part.outputStream().use { output -> input.copyTo(output) }
                }
                if (part.length() < MIN_BINARY_BYTES) {
                    part.delete()
                    error("Downloaded TorrServer binary is incomplete (${part.length()} bytes)")
                }
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                if (!System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT).contains("win")) {
                    target.setExecutable(true, false)
                }
            } finally {
                conn.disconnect()
            }
        }
    }
}
