package eu.kanade.tachiyomi.ui.player.cast.direct

import android.content.Context
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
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
import tachiyomi.core.common.preference.InMemoryPreferenceStore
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
    fun `a delayed status from before the join does not end the joined session`() = withReceiver { receiver ->
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)

        // Request 1 was the status query sent before joining; its answer lists no app of ours.
        receiver.sendReceiverStatus(requestId = 1, appRunning = false)
        // Statuses arrive in order: once this one is applied, the stale one has been handled.
        receiver.sendReceiverStatus(requestId = 1000, appRunning = true, volume = 0.8)
        withTimeout(5_000) { session.state.first { it.volumeLevel == 0.8 } }

        assertEquals(DirectCastState.Phase.CONNECTED, session.state.value.phase)
        session.disconnect()
    }

    @Test
    fun `a status received after the join still ends the session when the app is gone`() = withReceiver { receiver ->
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)

        receiver.sendReceiverStatus(requestId = 1000, appRunning = false)

        val ended = withTimeout(5_000) { session.awaitEnd() }
        assertEquals("The receiver closed the cast session", ended.endReason)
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
            val controller =
                DirectCastController(mockk<Context>(relaxed = true), PlayerPreferences(InMemoryPreferenceStore()))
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
        val controller =
            DirectCastController(mockk<Context>(relaxed = true), PlayerPreferences(InMemoryPreferenceStore()))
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
            val controller =
                DirectCastController(mockk<Context>(relaxed = true), PlayerPreferences(InMemoryPreferenceStore()))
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
    fun `a video the receiver plays at 1x is set to its speed`() = withReceiver { receiver ->
        receiver.appliesLoadedSpeed = false
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)

        session.load("{}", playbackRate = 2.0)

        withTimeout(15_000) { while (receiver.speedChanges.size < 2) delay(50) }
        assertEquals(listOf(1.99, 2.0), receiver.speedChanges)
        assertEquals(2.0, receiver.actualSpeed)
        session.disconnect()
    }

    @Test
    fun `a video that already plays at its speed never drops to 1x`() = withReceiver { receiver ->
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)

        session.load("{}", playbackRate = 2.0)
        delay(5_000)

        assertEquals(listOf(1.99, 2.0), receiver.speedChanges)
        session.disconnect()
    }

    @Test
    fun `a speed chosen while the video starts is kept`() = withReceiver { receiver ->
        val session = DirectCastSession.connect(LOCALHOST, receiver.port)

        session.load("{}", playbackRate = 2.0)
        session.setPlaybackRate(1.5)
        delay(4_000)

        assertEquals(1.5, receiver.speedChanges.last())
        assertEquals(1.5, receiver.actualSpeed)
        session.disconnect()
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
