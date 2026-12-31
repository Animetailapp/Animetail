package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.connection.direct.NoDirectConnectionException
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * One of the ways of reaching the same place.
 *
 * @param headStartMillis how long the one before has to connect until this one is tried too.
 */
internal class Attempt<T : Closeable>(val headStartMillis: Long, val connect: () -> T)

/**
 * Tries [attempts] in order without waiting for each one to fail, as a network that doesn't answer takes long to do it.
 * Blocks until any of them connects, and those that do it later are closed.
 *
 * @throws IOException the most useful of the failures, when none could.
 */
internal fun <T : Closeable> firstConnection(attempts: List<Attempt<T>>): T {
    val outcomes = LinkedBlockingQueue<Pair<Attempt<T>, Result<T>>>()
    val lock = Any()
    var isOver = false

    fun start(attempt: Attempt<T>) = thread(name = "watch-party-attempt", isDaemon = true) {
        val outcome = runCatching(attempt.connect)
        val isLate = synchronized(lock) { isOver.also { if (!it) outcomes += attempt to outcome } }
        if (isLate) outcome.onSuccess(Closeable::close)
    }

    val failures = mutableListOf<Throwable>()
    val waiting = ArrayDeque(attempts)
    var last: Attempt<T>? = null
    var running = 0

    fun startNext() {
        last = waiting.removeFirstOrNull()?.also(::start) ?: return
        running++
    }

    startNext()
    try {
        while (running > 0) {
            val next = waiting.firstOrNull()
            val finished = if (next == null) {
                outcomes.take()
            } else {
                outcomes.poll(next.headStartMillis, TimeUnit.MILLISECONDS)
            }
            if (finished == null) {
                startNext()
                continue
            }
            val (attempt, outcome) = finished
            running--
            outcome.onSuccess { return it }.onFailure { failures += it }
            if (attempt === last || running == 0) startNext()
        }
    } finally {
        val unused = synchronized(lock) {
            isOver = true
            outcomes.toList()
        }
        unused.forEach { (_, outcome) -> outcome.onSuccess(Closeable::close) }
    }
    throw failures.mostUseful()
}

/** That the networks don't let the devices connect directly is something the user can do something about. */
private fun List<Throwable>.mostUseful(): Throwable =
    find { it !is IOException }
        ?: find { it is NoDirectConnectionException }
        ?: firstOrNull()
        ?: IOException("There is no way to connect")
