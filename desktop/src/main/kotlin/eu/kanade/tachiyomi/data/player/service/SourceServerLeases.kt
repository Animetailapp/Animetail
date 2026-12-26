package eu.kanade.tachiyomi.data.player.service

import eu.kanade.tachiyomi.animesource.model.HttpServer
import java.util.Collections
import java.util.IdentityHashMap

/**
 * 1:1 desktop port of Android's `SourceServerLeases`.
 * Starts and stops local HTTP servers of sources with lease ref-counting.
 */
object SourceServerLeases {
    private val holders = IdentityHashMap<HttpServer, MutableSet<Any>>()

    @Synchronized
    fun acquire(holder: Any, server: HttpServer): Int? {
        release(holder, except = server)
        if (server !in holders) {
            val started = runCatching { server.start() }.isSuccess
            if (!started) return null
        }
        holders.getOrPut(server) { Collections.newSetFromMap(IdentityHashMap()) }.add(holder)
        return server.port
    }

    @Synchronized
    fun release(holder: Any) {
        release(holder, except = null)
    }

    private fun release(holder: Any, except: HttpServer?) {
        val iterator = holders.entries.iterator()
        while (iterator.hasNext()) {
            val (server, serverHolders) = iterator.next()
            if (server === except || !serverHolders.remove(holder) || serverHolders.isNotEmpty()) continue
            iterator.remove()
            runCatching { server.stop() }
        }
    }
}
