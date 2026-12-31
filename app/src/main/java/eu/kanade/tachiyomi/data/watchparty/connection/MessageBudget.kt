package eu.kanade.tachiyomi.data.watchparty.connection

import java.util.concurrent.TimeUnit

/**
 * How much a single connection can say, far more than the app ever does. Each message is work for the main thread of
 * the host, so whoever sends them without end would stop its app.
 */
internal class MessageBudget(private val nowMillis: () -> Long = { TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) }) {
    private var left = MESSAGES_AT_ONCE.toDouble()
    private var atMillis = nowMillis()

    /** False once there is nothing left. */
    fun take(): Boolean {
        val now = nowMillis()
        left = minOf(MESSAGES_AT_ONCE.toDouble(), left + (now - atMillis) * MESSAGES_PER_SECOND / MILLIS_PER_SECOND)
        atMillis = now
        if (left < 1) return false
        left--
        return true
    }

    companion object {
        const val MESSAGES_AT_ONCE = 200
        private const val MESSAGES_PER_SECOND = 20.0
        private const val MILLIS_PER_SECOND = 1_000
    }
}
