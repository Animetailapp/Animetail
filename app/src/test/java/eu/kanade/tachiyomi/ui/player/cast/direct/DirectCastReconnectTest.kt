package eu.kanade.tachiyomi.ui.player.cast.direct

import android.content.Context
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import java.io.IOException
import java.net.ServerSocket
import java.time.Duration

/** What stays on the phone when the receiver goes away on its own, and how it continues afterwards. */
class DirectCastReconnectTest {

    private lateinit var controller: DirectCastController

    @BeforeEach
    fun setUp() {
        CastTestMain.install()
        controller = DirectCastController(mockk<Context>(relaxed = true), PlayerPreferences(InMemoryPreferenceStore()))
    }

    @Test
    fun `closing the app on the TV keeps the video and the queue`() = withReceivers { tv, _ ->
        playTwoEpisodes(tv)

        tv.stopAppOnTv()

        val interrupted = awaitLostSession()
        assertEquals("TV", interrupted?.device?.name)
        assertNull(controller.session.value)
        assertEquals(listOf("one", "two"), controller.queue.value.items.map { it.contentId })
        assertEquals("one", controller.queue.value.current?.contentId)
    }

    @Test
    fun `reconnecting loads the same video where it was and keeps what follows`() = withReceivers { tv, sameTvLater ->
        playTwoEpisodes(tv)
        tv.hangUp()
        awaitLostSession()

        controller.resumeOn(sameTvLater.device())
        withTimeout(5_000) { controller.interrupted.first { it == null } }

        val load = sameTvLater.loads.single()
        assertEquals("one", load.getValue("media").jsonObject.getValue("contentId").jsonPrimitive.content)
        assertEquals(90.0, load.getValue("currentTime").jsonPrimitive.double, 5.0)
        assertEquals("one", controller.queue.value.current?.contentId)
        assertEquals("two", controller.queue.value.next?.contentId)
    }

    @Test
    fun `a device that can't be reached leaves everything as it was`() = withReceivers { tv, _ ->
        playTwoEpisodes(tv)
        tv.hangUp()
        val interrupted = awaitLostSession()

        assertThrows(IOException::class.java) { runBlocking { controller.resumeOn(unreachableDevice()) } }

        assertEquals(interrupted, controller.interrupted.value)
        assertNull(controller.device.value)
        assertEquals(2, controller.queue.value.items.size)
    }

    @Test
    fun `connecting without continuing leaves the queue ready to play`() = withReceivers { tv, other ->
        playTwoEpisodes(tv)
        tv.hangUp()
        awaitLostSession()
        runCatching { controller.connect(other.device()) }

        controller.skipToNext()

        assertEquals("two", controller.queue.value.current?.contentId)
        assertNull(controller.interrupted.value)
        assertNull(controller.stoppedAtSeconds.value)
    }

    @Test
    fun `disconnecting from the phone forgets a lost session`() = withReceivers { tv, _ ->
        playTwoEpisodes(tv)
        tv.hangUp()
        awaitLostSession()

        controller.endSession()

        assertNull(controller.interrupted.value)
        assertEquals(emptyList<DirectCastItem>(), controller.queue.value.items)
    }

    @Test
    fun `with the setting off a lost session is forgotten`() = withReceivers { tv, _ ->
        val keepsQueue = InMemoryPreferenceStore.InMemoryPreference("pref_cast_keep_queue_on_drop", false, true)
        val preferences = PlayerPreferences(InMemoryPreferenceStore(sequenceOf(keepsQueue)))
        controller = DirectCastController(mockk<Context>(relaxed = true), preferences)
        playTwoEpisodes(tv)

        tv.stopAppOnTv()

        withTimeout(5_000) { controller.queue.first { it.items.isEmpty() } }
        assertNull(controller.interrupted.value)
    }

    // The device is the last thing the controller lets go of.
    private suspend fun awaitLostSession(): InterruptedCast? = withTimeout(5_000) {
        controller.interrupted.first { it != null }.also { controller.device.first { it == null } }
    }

    private suspend fun playTwoEpisodes(tv: FakeCastReceiver) {
        controller.connect(tv.device())
        controller.play("""{"media":{"contentId":"one"},"currentTime":90}""")
        controller.enqueue("""{"media":{"contentId":"two"}}""")
    }

    private fun FakeCastReceiver.device() = deviceAt(port)

    // Not a closed receiver: on Linux, one that was waiting for a connection can still accept it while it closes.
    private fun unreachableDevice() = deviceAt(ServerSocket(0).use { it.localPort })

    private fun deviceAt(port: Int) = DirectCastDevice(id = "tv", name = "TV", host = "127.0.0.1", port = port)

    private fun withReceivers(block: suspend CoroutineScope.(FakeCastReceiver, FakeCastReceiver) -> Unit) {
        FakeCastReceiver().use { first ->
            FakeCastReceiver().use { second ->
                assertTimeoutPreemptively(Duration.ofSeconds(30)) { runBlocking { block(first, second) } }
            }
        }
    }
}
