package eu.kanade.tachiyomi.data.player.service

import eu.kanade.tachiyomi.animesource.model.HttpServer
import java.util.Collections
import java.util.IdentityHashMap

/**
 * Starts and stops the local servers of sources on behalf of everyone using them.
 *
 * A source hands out the same server to every caller of `createHttpServer()`, so the player, the
 * downloader, casting and the external player service can be serving from it at once. Each of them
 * holds a lease, and the server is only stopped once the last lease is released: stopping it for
 * one would cut off the others, like a finished download ending the episode being cast.
 */
object SourceServerLeases {

    private val holders = IdentityHashMap<HttpServer, MutableSet<Any>>()

    /**
     * Starts [server] if needed and records [holder] as using it. A holder keeps one lease: taking
     * another releases the server it held before.
     *
     * @return the port the server listens on, or null if it couldn't be started.
     */
    @Synchronized
    fun acquire(holder: Any, server: HttpServer): Int? {
        release(holder, except = server)
        if (!server.isRunning()) server.start()
        if (!server.isRunning()) {
            holders.remove(server)
            return null
        }
        holders.getOrPut(server) { newIdentitySet() }.add(holder)
        return server.listeningPort
    }

    /** Releases the server [holder] uses, stopping it if no one else does. */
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
            server.stop()
        }
    }

    private fun newIdentitySet(): MutableSet<Any> = Collections.newSetFromMap(IdentityHashMap())
}
