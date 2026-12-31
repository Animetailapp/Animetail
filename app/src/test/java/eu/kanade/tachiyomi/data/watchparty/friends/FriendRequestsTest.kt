package eu.kanade.tachiyomi.data.watchparty.friends

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FriendRequestsTest {
    private val key = FriendKey.new()

    @Test
    fun `two people are friends once both want to`() {
        val answered = FriendRequests().receive("ana", key).ask("ana")
        val asked = FriendRequests().ask("ana").receive("ana", key)
        listOf(answered, asked).forEach {
            assertEquals(FriendRequests(accepted = setOf("ana")), it)
        }
        assertTrue(FriendRequests().receive("ana", key).accepted.isEmpty())
        assertTrue(FriendRequests().ask("ana").accepted.isEmpty())
    }

    @Test
    fun `whoever was refused can't ask again, unless this user asks`() {
        val refused = FriendRequests().receive("ana", key).refuse("ana")
        assertEquals(refused, refused.receive("ana", key))
        assertEquals(setOf("ana"), refused.ask("ana").receive("ana", key).accepted)
    }

    @Test
    fun `whoever is no longer a friend can be one again`() {
        val apart = FriendRequests(accepted = setOf("ana")).forget("ana")
        assertEquals(FriendRequests(), apart)
        assertEquals(setOf("ana"), apart.receive("ana", key).ask("ana").accepted)
    }

    @Test
    fun `what isn't a key is ignored`() {
        listOf("", "text", key + key).forEach {
            assertEquals(FriendRequests(), FriendRequests().receive("ana", it))
        }
    }

    @Test
    fun `the mark is another one in each room and for each person`() {
        val mark = FriendKey.mark(key, "room")
        assertEquals(mark, FriendKey.mark(key, "room"))
        assertNotEquals(mark, FriendKey.mark(key, "other"))
        assertNotEquals(mark, FriendKey.mark(FriendKey.new(), "room"))
        assertFalse(key in mark)
    }

    @Test
    fun `a friend is told by the mark of that room only`() {
        val friends = listOf(Friend(FriendKey.new(), "Luis"), Friend(key, "Ana"))
        assertTrue(friends.isMarkOfAny(FriendKey.mark(key, "room"), "room"))
        assertFalse(friends.isMarkOfAny(FriendKey.mark(key, "another"), "room"))
        assertFalse(friends.isMarkOfAny(FriendKey.mark(FriendKey.new(), "room"), "room"))
        assertFalse(friends.isMarkOfAny(key, "room"))
    }

    @Test
    fun `friends recognize each other in a room, and nobody else can use that mark`() {
        val key = FriendKey.new()
        val friends = listOf(Friend(FriendKey.new(), "Luis"), Friend(key, "Ana"))
        val mark = FriendKey.personMark(key, "room", "ana")
        assertTrue(friends.isPersonMarkOfAny(mark, "room", "ana"))
        assertFalse(friends.isPersonMarkOfAny(mark, "room", "someone else"))
        assertFalse(friends.isPersonMarkOfAny(mark, "other room", "ana"))
        assertFalse(friends.isMarkOfAny(mark, "room"))
    }
}
