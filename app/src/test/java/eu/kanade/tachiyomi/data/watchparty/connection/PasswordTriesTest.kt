package eu.kanade.tachiyomi.data.watchparty.connection

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PasswordTriesTest {
    private var now = 0L
    private val tries = PasswordTries { now }

    private fun takeAll(place: String) = generateSequence { tries.take(place) }.takeWhile { it }.count()

    @Test
    fun `after a few tries there is only one from time to time`() {
        assertEquals(PasswordTries.TRIES_AT_ONCE, takeAll("a"))
        now += PasswordTries.MILLIS_PER_TRY - 1
        assertFalse(tries.take("a"))
        now += 1
        assertEquals(1, takeAll("a"))
    }

    @Test
    fun `one place doesn't use up the tries of another`() {
        takeAll("a")
        assertTrue(tries.take("b"))
    }

    @Test
    fun `right passwords don't count`() = repeat(PasswordTries.TRIES_AT_ONCE * 3) {
        assertTrue(tries.take("a"))
        tries.giveBack("a")
    }

    @Test
    fun `it doesn't remember more places than it can`() {
        repeat(PasswordTries.MAX_PLACES) { assertTrue(tries.take("$it")) }
        assertFalse(tries.take("another"))
        now += PasswordTries.MILLIS_PER_TRY
        assertTrue(tries.take("another"))
    }
}
