package eu.kanade.tachiyomi.data.watchparty.friends

import eu.kanade.tachiyomi.data.watchparty.connection.LanAddress
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FriendLetterTest {
    private val ana = Friend(FriendKey.new(), "Ana")
    private val luis = Friend(FriendKey.new(), "Luis")
    private val stranger = Friend(FriendKey.new(), "Eva")
    private val invitation = RoomInvitation(
        roomId = "ab".repeat(16),
        name = "Friday",
        lan = LanAddress("192.168.1.5", 4000),
        needsPassword = false,
        ticket = "cd".repeat(32),
    )
    private val letter = FriendLetter.write(invitation, ownKey = ana.key, friendKey = luis.key, NOW)

    @Test
    fun `a friend knows who invites them and where`() =
        assertEquals(
            FriendInvitation(ana, invitation),
            FriendLetter.read(letter, luis.key, listOf(stranger, ana), NOW),
        )

    @Test
    fun `nobody else can read it`() {
        assertNull(FriendLetter.read(letter, stranger.key, listOf(ana, luis), NOW))
        assertNull(FriendLetter.read(letter, luis.key, listOf(stranger), NOW))
    }

    @Test
    fun `it can't be sent back to whoever wrote it`() =
        assertNull(FriendLetter.read(letter, ana.key, listOf(luis), NOW))

    @Test
    fun `an old one isn't shown`() =
        assertNull(FriendLetter.read(letter, luis.key, listOf(ana), NOW + 11 * 60_000))

    private companion object {
        const val NOW = 1_800_000_000_000
    }
}
