package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.connection.LanAddress
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class NearbyRoomsTest {
    private val fast = RoomInvitation("fast", "Fast", LanAddress("192.168.1.2", 4_000), false)
    private val slow = RoomInvitation("slow", "Slow", LanAddress("192.168.1.3", 4_000), false)

    private fun glimpse(title: String) = HostMessage.Glimpse(RoomListing(name = "Room", host = "Ana", title = title))

    @Test
    fun `a room that takes long doesn't hold back the others`() = runTest {
        val never = CompletableDeferred<HostMessage.Glimpse?>()
        var shown = emptyList<NearbyRoom>()
        backgroundScope.launch {
            MutableStateFlow(RoomSearch(listOf(fast, slow)))
                .withDetails { if (it == slow) never.await() else glimpse("Akira") }
                .collect { shown = it.rooms }
        }
        runCurrent()
        assertEquals(listOf("Akira", null), shown.map { it.listing?.title })
        assertEquals(listOf(true, false), shown.map { it.isAsked })
    }

    @Test
    fun `what a room said stays when it doesn't answer once`() = runTest {
        var answers = true
        var shown = emptyList<NearbyRoom>()
        backgroundScope.launch {
            MutableStateFlow(RoomSearch(listOf(fast)))
                .withDetails { if (answers) glimpse("Akira") else null }
                .collect { shown = it.rooms }
        }
        runCurrent()
        answers = false
        advanceTimeBy(11.seconds)
        assertEquals("Akira", shown.single().listing?.title)
        advanceTimeBy(1.minutes)
        assertNull(shown.single().listing)
    }

    @Test
    fun `what was known is shown at once the next time`() = runTest {
        val seen = mutableListOf<NearbyRoom>()
        backgroundScope.launch {
            MutableStateFlow(RoomSearch(listOf(fast, slow)))
                .withDetails(mutableMapOf("fast" to glimpse("Akira"))) { null }
                .collect { seen += it.rooms }
        }
        runCurrent()
        assertEquals("Akira", seen.first { it.id == "fast" }.listing?.title)
        assertFalse(seen.last { it.id == "slow" }.isAsked)
        advanceTimeBy(3.seconds)
        assertTrue(seen.last { it.id == "slow" }.isAsked)
    }
}
