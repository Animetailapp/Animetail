package eu.kanade.tachiyomi.data.watchparty.connection

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WaysToEnterTest {
    private val found =
        RoomInvitation("ab".repeat(16), "Friday", LanAddress("192.168.1.5", 4000), needsPassword = false)
    private val app = WayIn.Through(Relay.Animetail)
    private val public = WayIn.Through(PartyServer.Public)
    private val syncplay = WayIn.Through(PartyServer.Syncplay)

    private fun ways(invitation: RoomInvitation, lastWay: WayIn? = null) =
        waysToEnter(invitation, lastWay).map { it.first }

    @Test
    fun `a room found in the network can be entered through its servers once the host says them`() {
        assertEquals(listOf(WayIn.SameNetwork), ways(found))
        val known = found.knowing(listOf(Relay.Animetail, PartyServer.Public))
        assertEquals(listOf(WayIn.SameNetwork, app, public), ways(known, lastWay = WayIn.SameNetwork))
    }

    @Test
    fun `an invitation without a way in from the internet is only for the network of the host`() {
        assertTrue(found.isOnlyNearby)
        assertTrue(found.copy(online = OnlineAccess()).isOnlyNearby)
        assertFalse(found.copy(online = OnlineAccess(key = "k")).isOnlyNearby)
        assertFalse(found.knowing(listOf(Relay.Animetail)).isOnlyNearby)
    }

    @Test
    fun `the servers are tried in the order of the host`() {
        val invited = found.copy(online = OnlineAccess(listOf(PartyServer.Public, Relay.Animetail), key = "k"))
        assertEquals(listOf(WayIn.SameNetwork, WayIn.Direct, public, app), ways(invited))
    }

    @Test
    fun `whoever comes back starts with the way they had`() {
        val invited = found.copy(online = OnlineAccess(listOf(PartyServer.Public, Relay.Animetail), key = "k"))
        assertEquals(listOf(app, WayIn.SameNetwork, WayIn.Direct, public), ways(invited, lastWay = app))
    }

    @Test
    fun `nobody has to wait long for a server when coming back`() {
        val invited = found.copy(online = OnlineAccess(listOf(Relay.Animetail), key = "k"))
        fun waitFor(lastWay: WayIn?) = waysToEnter(invited, lastWay).takeWhile { it.first != app }.sumOf { it.second } +
            waysToEnter(invited, lastWay).first { it.first == app }.second
        assertTrue(waitFor(WayIn.SameNetwork) < 6_000)
        assertTrue(waitFor(null) > waitFor(WayIn.SameNetwork))
    }

    @Test
    fun `Syncplay only takes back who entered through it`() {
        val invited = found.copy(online = OnlineAccess(listOf(PartyServer.Syncplay, Relay.Animetail), key = "k"))
        assertTrue(syncplay in ways(invited))
        assertFalse(syncplay in ways(invited, lastWay = app))
        assertEquals(syncplay, ways(invited, lastWay = syncplay).first())
    }

    @Test
    fun `the direct key of the invitation isn't lost with the new servers`() {
        val invited = found.copy(online = OnlineAccess(listOf(PartyServer.Public), key = "k"))
        assertEquals(OnlineAccess(listOf(Relay.Animetail), "k"), invited.knowing(listOf(Relay.Animetail)).online)
        assertEquals(invited, invited.knowing(emptyList()))
    }
}
