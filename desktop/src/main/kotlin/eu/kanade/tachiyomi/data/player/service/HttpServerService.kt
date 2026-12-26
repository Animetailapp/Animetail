package eu.kanade.tachiyomi.data.player.service

import eu.kanade.tachiyomi.animesource.model.HttpServer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pure JVM lifecycle wrapper matching Android's `HttpServerService`.
 */
object HttpServerService {
    private val active = AtomicBoolean(false)

    val isRunning: Boolean
        get() = active.get()

    fun start(server: HttpServer): Int? {
        val port = SourceServerLeases.acquire(this, server)
        active.set(port != null)
        return port
    }

    fun stop() {
        SourceServerLeases.release(this)
        active.set(false)
    }
}
