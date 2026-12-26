package eu.kanade.tachiyomi.util

import java.net.URLEncoder

/**
 * Pure-JVM desktop lifecycle manager for [LocalHttpServer] (replaces Android ForegroundService).
 */
class LocalHttpServerService(
    private val port: Int = DEFAULT_PORT,
) {
    @Volatile
    private var server: LocalHttpServer? = null

    val isRunning: Boolean
        get() = server != null

    val activePort: Int
        get() = server?.listeningPort ?: port

    @Synchronized
    fun start(): Int {
        server?.let { return it.listeningPort }
        val instance = LocalHttpServer(port)
        instance.start(5_000, false)
        server = instance
        return instance.listeningPort
    }

    @Synchronized
    fun stop() {
        server?.stop()
        server = null
    }

    fun isIdle(idleMs: Long): Boolean = server?.isIdle(idleMs) ?: true

    fun fileUrl(host: String, uriOrPath: String): String {
        val encoded = URLEncoder.encode(uriOrPath, Charsets.UTF_8.name())
        return "http://$host:$activePort${LocalHttpServer.FILE_PATH}?uri=$encoded"
    }

    companion object {
        const val DEFAULT_PORT: Int = 0
    }
}
