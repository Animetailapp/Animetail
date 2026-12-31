package eu.kanade.tachiyomi.data.watchparty.connection

import okio.ByteString.Companion.decodeBase64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InvitationLinkTest {
    private val id = "0123456789abcdef".repeat(2)
    private val invitation = RoomInvitation(
        roomId = id,
        name = "Viernes / 🎬",
        lan = LanAddress("192.168.1.250", 41_000),
        needsPassword = true,
        ticket = id.repeat(2),
        online = OnlineAccess(
            servers = listOf(
                Relay.Animetail,
                PartyServer.Public,
                PartyServer.Syncplay,
                Relay.Own("https://relay.example.org"),
            ),
            key = id,
        ),
    )

    @Test
    fun `it survives being shared in a text`() {
        assertEquals(invitation, InvitationLink.find("Join us:\n${InvitationLink.of(invitation)}\nSee you"))
        listOf(
            invitation.copy(ticket = null),
            invitation.copy(lan = null),
            invitation.copy(online = null, needsPassword = false),
            invitation.copy(online = OnlineAccess(key = id)),
            invitation.copy(online = OnlineAccess(listOf(PartyServer.Public))),
        ).forEach { assertEquals(it, InvitationLink.find(InvitationLink.of(it))) }
    }

    @Test
    fun `what isn't a whole invitation is refused`() {
        val link = InvitationLink.of(invitation)
        assertNull(InvitationLink.find("animetail://watch-party"))
        assertNull(InvitationLink.find("animetail://watch-party/v2/join/"))
        assertNull(InvitationLink.find("animetail://watch-party/v2/join/AAAA"))
        assertNull(InvitationLink.find(link.dropLast(12)))
        assertNull(InvitationLink.find(link.replace("/v2/", "/v3/")))
        assertNull(InvitationLink.find(InvitationLink.of(invitation.copy(lan = null, online = null))))
        assertNull(InvitationLink.find(InvitationLink.of(invitation.copy(lan = LanAddress("192.168.1.2", 99_999)))))
        assertNull(InvitationLink.find(InvitationLink.of(invitation.copy(roomId = "0123"))))
    }

    @Test
    fun `it never has the address of the server of the app`() {
        val token = InvitationLink.of(invitation.copy(online = OnlineAccess(listOf(Relay.Animetail))))
            .substringAfterLast('/').decodeBase64()!!.utf8()
        assertFalse("http" in token)
        assertTrue(invitation.name in token)
    }

    @Test
    fun `a ticket of another length isn't valid`() {
        assertNull(InvitationLink.find(InvitationLink.of(invitation.copy(ticket = id))))
    }
}
