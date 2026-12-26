package eu.kanade.tachiyomi.data.connections.discord

/**
 * Runs the calls to a native library one at a time and only between its start and its end, so none can reach it after
 * it was destroyed.
 *
 * The library may call back while it holds its own lock, so neither these callbacks nor code holding a lock they need
 * may call this class.
 */
internal class NativeLifecycle {

    private val lock = Any()
    private var isStarted = false

    /** Runs [start] unless already started; it stays stopped when [start] returns false. */
    fun start(start: () -> Boolean) = synchronized(lock) {
        if (!isStarted) isStarted = start()
    }

    /** Runs [call] if started, or drops it. */
    fun whileStarted(call: () -> Unit) = synchronized(lock) {
        if (isStarted) call()
    }

    /** Waits for the call in progress and runs [stop]; the calls that come later are dropped. */
    fun stop(stop: () -> Unit) = synchronized(lock) {
        if (isStarted) {
            isStarted = false
            stop()
        }
    }
}
