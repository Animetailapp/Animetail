package eu.kanade.tachiyomi.ui.player.cast

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EpisodeProgressWritesTest {

    private val writes = EpisodeProgressWrites()
    private val saved = mutableListOf<String>()

    @Test
    fun `a device position still pending when the phone moves is dropped`() = runTest {
        val revision = writes.revision(EPISODE)

        writes.onPhoneMoved(EPISODE)
        writes.fromPhone { saved += "phone" }

        assertFalse(writes.fromDevice(EPISODE, revision) { saved += "device" })
        assertEquals(listOf("phone"), saved)
    }

    @Test
    fun `a device write already running ends before the phone's`() = runTest {
        val slowDatabase = CompletableDeferred<Unit>()
        launch {
            writes.fromDevice(EPISODE, writes.revision(EPISODE)) {
                slowDatabase.await()
                saved += "device"
            }
        }
        runCurrent()

        writes.onPhoneMoved(EPISODE)
        launch { writes.fromPhone { saved += "phone" } }
        runCurrent()
        slowDatabase.complete(Unit)
        runCurrent()

        assertEquals(listOf("device", "phone"), saved)
    }

    @Test
    fun `a device position read after the phone moved is written`() = runTest {
        writes.onPhoneMoved(EPISODE)

        assertTrue(writes.fromDevice(EPISODE, writes.revision(EPISODE)) { saved += "device" })
        assertEquals(listOf("device"), saved)
    }

    @Test
    fun `moving in another episode keeps the device's position`() = runTest {
        val revision = writes.revision(EPISODE)
        writes.onPhoneMoved(EPISODE + 1)

        assertTrue(writes.fromDevice(EPISODE, revision) { saved += "device" })
    }

    private companion object {
        const val EPISODE = 1L
    }
}
