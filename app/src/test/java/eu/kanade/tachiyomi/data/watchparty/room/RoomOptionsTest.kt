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
    fun `the next room opens the way the last one was saved`() {
        for (invitesOnline in listOf(true, false)) {
            for (isListed in listOf(true, false)) {
                val options = RoomOptions(invitesOnline = invitesOnline, isListed = isListed)
                assertEquals(options, readSaved(Json.encodeToString(options)))
            }
        }
    }

    @Test
    fun `a room saved as listed but closed to other networks stays closed after updating`() {
        assertEquals(RoomOptions(invitesOnline = false, isListed = true), readSaved("""{"isListed":true}"""))
    }

    @Test
    fun `a room saved as open to invitations only isn't listed after updating`() {
        assertEquals(RoomOptions(invitesOnline = true, isListed = false), readSaved("""{"invitesOnline":true}"""))
    }

    @Test
    fun `a room saved without choosing who could enter opens to anyone after updating`() {
        assertEquals(RoomOptions(), readSaved("{}"))
        assertEquals(RoomOptions(isDiscoverable = false), readSaved("""{"isDiscoverable":false}"""))
    }

    private fun readSaved(json: String) = Json.decodeFromString(SavedRoomOptionsSerializer, json)
}
