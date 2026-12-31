package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HeldToRoomTest {
    private val content = WatchedContent("Hero Story", episodeNumber = 1.0, episodeName = "", sourceName = "Source")

    @Test
    fun `a guest is held to the room unless the host says otherwise`() {
        assertTrue(state("guest", content, RoomSettings()).isHeldToRoom)
        assertFalse(state("guest", content, RoomSettings(participantsCanWatchOther = true)).isHeldToRoom)
    }

    @Test
    fun `neither the host nor a room without a video hold anyone`() {
        assertFalse(state("host", content, RoomSettings()).isHeldToRoom)
        assertFalse(state("guest", null, RoomSettings()).isHeldToRoom)
    }

    private fun state(selfId: String, watched: WatchedContent?, rules: RoomSettings) = WatchPartyState.InRoom(
        room = mockk<WatchPartyRoom> {
            every { hostId } returns "host"
            every { content } returns watched
            every { settings } returns rules
        },
        selfId = selfId,
    )
}
