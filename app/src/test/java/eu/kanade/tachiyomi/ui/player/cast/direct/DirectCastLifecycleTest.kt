package eu.kanade.tachiyomi.ui.player.cast.direct

import android.content.Context
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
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

    @Test
    fun `cancelling a connect to a device that never answers TLS closes the socket`() {
        FakeCastReceiver(FakeCastReceiver.Mode.SILENT).use { receiver ->
            assertTimeoutPreemptively(Duration.ofSeconds(10)) {
                runBlocking {
                    val connecting = async(Dispatchers.IO) { DirectCastSession.connect(LOCALHOST, receiver.port) }
                    assertTrue(receiver.awaitConnection())
                    connecting.cancelAndJoin()
                }
            }
            assertTrue(receiver.awaitSenderClosed(5), "the abandoned socket was left open")
        }
    }

    @Test
    fun `a connect that never gets a TLS answer times out and closes the socket`() {
        FakeCastReceiver(FakeCastReceiver.Mode.SILENT).use { receiver ->
            assertTimeoutPreemptively(Duration.ofSeconds(30)) {
                assertThrows<Exception> { runBlocking { DirectCastSession.connect(LOCALHOST, receiver.port) } }
            }
            assertTrue(receiver.awaitSenderClosed(5), "the socket was left open after the failed handshake")
        }
    }

    @Test
    fun `a cancelled attempt does not forget the device picked after it`() = withReceiver { receiver ->
        FakeCastReceiver(FakeCastReceiver.Mode.SILENT).use { silent ->
            val controller = DirectCastController(mockk<Context>(relaxed = true))
            val slow = DirectCastDevice(id = "slow", name = "Slow", host = LOCALHOST, port = silent.port)
            val good = DirectCastDevice(id = "good", name = "Good", host = LOCALHOST, port = receiver.port)

            // The user taps a device that hangs, then another one: the first attempt is cancelled.
            val first = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { controller.connect(slow) }
            assertTrue(silent.awaitConnection())
            first.cancel()
            controller.connect(good)
            // The first attempt only gets to clean up once its socket is done with.
            silent.hangUp()
            runCatching { first.await() }.exceptionOrNull().let {
                assertTrue(it is CancellationException, "the first attempt ended with $it")
            }
            yield()

            assertEquals(good, controller.device.value)
            assertEquals(DirectCastState.Phase.CONNECTED, controller.session.value?.state?.value?.phase)
            controller.session.value?.disconnect()
            // Let the controller see the end on its main-thread scope before the test's main dispatcher goes.
            withTimeout(5_000) {
                controller.session.first { it == null }
                controller.state.first { it == null }
            }
        }
    }

    @Test
    fun `ending the session forgets it at once and closes the connection`() = withReceiver { receiver ->
        val controller = DirectCastController(mockk<Context>(relaxed = true))
        val device = DirectCastDevice(id = "tv", name = "TV", host = LOCALHOST, port = receiver.port)
        controller.connect(device)

        controller.endSession()

        assertEquals(null, controller.session.value)
        assertEquals(null, controller.device.value)
        assertTrue(receiver.awaitSenderClosed(seconds = 15), "the connection stayed open")
    }

    @Test
    fun `ending while connecting closes the connection without waiting for the receiver`() = withReceiver { _ ->
        FakeCastReceiver(FakeCastReceiver.Mode.SILENT).use { silent ->
            val controller = DirectCastController(mockk<Context>(relaxed = true))
            val slow = DirectCastDevice(id = "slow", name = "Slow", host = LOCALHOST, port = silent.port)
            val connecting = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) {
                runCatching { controller.connect(slow) }
            }
            assertTrue(silent.awaitConnection())

            controller.endSession()
            assertEquals(null, controller.device.value)

            assertTrue(silent.awaitSenderClosed(seconds = 3), "the connection stayed open")
            assertTrue(withTimeout(3_000) { connecting.await() }.isFailure)
            assertEquals(null, controller.session.value)
        }
    }

    @Test
    fun `the answer to a command doesn't undo a newer status`() = withReceiver { receiver ->
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)
        session.load("{}")

        val pausing = launch(main) { session.pause() }
        // Whoever paused is kept from reading the answer until the status after it is applied.
        val busy = launch(main) { runBlocking { session.state.first { it.media?.playerState == PlayerState.PAUSED } } }
        joinAll(pausing, busy)

        assertEquals(PlayerState.PAUSED, session.state.value.media?.playerState)
        session.disconnect()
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
