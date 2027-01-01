package eu.kanade.tachiyomi.data.watchparty.room

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RoomOptionsTest {
    @Test
    fun `a room is open to anyone, who has to ask the host`() {
        val options = RoomOptions()
        assertTrue(options.invitesOnline)
        assertTrue(options.isListed)
        assertTrue(options.settings.approveJoins)
    }

    @Test
    fun `the next room stays closed for whoever chose it`() {
        val closed = RoomOptions(invitesOnline = false, isListed = false)
        assertEquals(closed, Json.decodeFromString<RoomOptions>(Json.encodeToString(closed)))
    }
}
