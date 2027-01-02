package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.connection.direct.NoDirectConnectionException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@Timeout(10)
class FirstConnectionTest {
    private class Connection(val name: String) : Closeable {
        val closed = CountDownLatch(1)
        override fun close() = closed.countDown()
    }

    private val never = CountDownLatch(1)

    private fun works(name: String, headStart: Long = LONG) = Attempt(headStart) { Connection(name) }
    private fun fails(headStart: Long = LONG) = Attempt<Connection>(headStart) { throw IOException("Unreachable") }
    private fun silent(headStart: Long = LONG) = Attempt<Connection>(headStart) {
        never.await()
        throw IOException("It took too long")
    }

    @Test
    fun `the first one is used when it works, without trying the others`() {
        var isTried = false
        val other = Attempt(LONG) { Connection("other").also { isTried = true } }
        assertEquals("first", firstConnection(listOf(works("first"), other)).name)
        assertFalse(isTried)
    }

    @Test
    fun `one that fails gives way to the next one at once`() {
        assertEquals("third", firstConnection(listOf(fails(), fails(), works("third"))).name)
    }

    @Test
    fun `one that doesn't answer only holds back the next one for its head start`() {
        assertEquals("second", firstConnection(listOf(silent(), works("second", headStart = 50))).name)
    }

    @Test
    fun `whoever connects after another did is closed`() {
        val mayConnect = CountDownLatch(1)
        val late = Connection("late")
        val slow = Attempt(LONG) { late.also { mayConnect.await() } }
        assertEquals("fast", firstConnection(listOf(slow, works("fast", headStart = 50))).name)
        mayConnect.countDown()
        assertTrue(late.closed.await(5, TimeUnit.SECONDS))
    }

    @Test
    fun `when none works, that the networks don't let them connect directly is what is told`() {
        val direct = Attempt<Connection>(LONG) { throw NoDirectConnectionException() }
        assertThrows(NoDirectConnectionException::class.java) { firstConnection(listOf(fails(), direct, fails())) }
    }

    private companion object {
        const val LONG = 60_000L
    }
}
