package eu.kanade.tachiyomi.data.download.anime

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** Keeps the connections open to a host at the same time under a [limit] that can go down while they are in use. */
internal class HostConnections(limit: Int) {

    private val lock = ReentrantLock()
    private val released = lock.newCondition()
    private var open = 0

    @Volatile
    var limit = limit
        private set

    /** Connections already open go on, but no other opens until fewer than [newLimit] are left. */
    fun reduceTo(newLimit: Int) = lock.withLock {
        limit = minOf(limit, newLimit)
    }

    /** Runs [transfer] when the limit allows one more connection, which stays in use until it returns. */
    fun <T> withConnection(transfer: () -> T): T {
        lock.withLock {
            while (open >= limit) released.await()
            open++
        }
        try {
            return transfer()
        } finally {
            lock.withLock {
                open--
                released.signalAll()
            }
        }
    }
}
