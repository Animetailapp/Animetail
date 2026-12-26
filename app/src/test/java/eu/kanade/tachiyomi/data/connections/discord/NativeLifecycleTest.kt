package eu.kanade.tachiyomi.data.connections.discord

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class NativeLifecycleTest {

    private val lifecycle = NativeLifecycle()
    private val calls = Collections.synchronizedList(mutableListOf<String>())

    @Test
    fun `a destroy during a reconnect waits for it and drops the connect that comes later`() {
        lifecycle.start { true }
        val reconnecting = CountDownLatch(1)
        val tokenSet = CountDownLatch(1)
        val reconnect = thread {
            lifecycle.whileStarted {
                reconnecting.countDown()
                tokenSet.await(5, TimeUnit.SECONDS)
                calls += "set token"
            }
        }
        assertTrue(reconnecting.await(5, TimeUnit.SECONDS))
        val destroy = thread { lifecycle.stop { calls += "destroy" } }
        waitUntilBlocked(destroy)

        tokenSet.countDown()
        reconnect.join(5_000)
        destroy.join(5_000)
        lifecycle.whileStarted { calls += "connect" }

        assertEquals(listOf("set token", "destroy"), calls)
    }

    @Test
    fun `a reconnect that lost the race against destroy does nothing`() {
        lifecycle.start { true }
        lifecycle.stop { calls += "destroy" }

        lifecycle.whileStarted { calls += "set token" }

        assertEquals(listOf("destroy"), calls)
    }

    @Test
    fun `a destroy while callbacks are processed waits for them and drops the next round`() {
        lifecycle.start { true }
        val processing = CountDownLatch(1)
        val callbackDelivered = CountDownLatch(1)
        val finished = AtomicBoolean()
        val callbacks = thread {
            while (!finished.get()) {
                lifecycle.whileStarted {
                    processing.countDown()
                    callbackDelivered.await(5, TimeUnit.SECONDS)
                    calls += "run callbacks"
                }
                Thread.sleep(1)
            }
        }
        assertTrue(processing.await(5, TimeUnit.SECONDS))
        val destroy = thread { lifecycle.stop { calls += "destroy" } }
        waitUntilBlocked(destroy)

        callbackDelivered.countDown()
        destroy.join(5_000)
        Thread.sleep(50)
        finished.set(true)
        callbacks.join(5_000)

        assertEquals("run callbacks", calls.first())
        assertEquals("destroy", calls.last())
    }

    @Test
    fun `a failed start can be tried again`() {
        lifecycle.start { false }
        lifecycle.whileStarted { calls += "too early" }
        lifecycle.start { true }
        lifecycle.whileStarted { calls += "connect" }

        assertEquals(listOf("connect"), calls)
    }

    private fun waitUntilBlocked(thread: Thread) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (thread.state != Thread.State.BLOCKED && System.nanoTime() < deadline) Thread.sleep(5)
        assertEquals(Thread.State.BLOCKED, thread.state)
    }
}
