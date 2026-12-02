package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import java.time.Duration

/** Connection lifecycle against a receiver on localhost: what happens to the socket when a session ends or never starts. */
@OptIn(ExperimentalCoroutinesApi::class)
class DirectCastLifecycleTest {

    private val main = newSingleThreadContext("main")

    @BeforeEach
    fun setUp() = Dispatchers.setMain(main)

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        main.close()
    }

    @Test
    fun `the connection is closed when the receiver app is stopped from the TV`() = withReceiver { receiver ->
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)
        receiver.stopAppOnTv()

        val ended = withTimeout(5_000) { session.awaitEnd() }
        assertEquals("The receiver closed the cast session", ended.endReason)
        // Without closing the socket, the heartbeat would keep pinging a receiver we no longer use.
        assertTrue(receiver.awaitSenderClosed(5), "the sender kept its socket to the receiver open")
    }

    @Test
    fun `the connection is closed when the receiver drops the connection`() = withReceiver { receiver ->
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)
        receiver.hangUp()

        val ended = withTimeout(5_000) { session.awaitEnd() }
        assertEquals(DirectCastState.Phase.ENDED, ended.phase)
    }

    private fun withReceiver(block: suspend kotlinx.coroutines.CoroutineScope.(FakeCastReceiver) -> Unit) {
        FakeCastReceiver().use { receiver ->
            assertTimeoutPreemptively(Duration.ofSeconds(30)) { runBlocking { block(receiver) } }
        }
    }

    private companion object {
        const val LOCALHOST = "127.0.0.1"
    }
}
