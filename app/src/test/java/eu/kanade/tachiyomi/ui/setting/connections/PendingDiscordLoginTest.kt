package eu.kanade.tachiyomi.ui.setting.connections

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.concurrent.thread

class PendingDiscordLoginTest {

    private val login = PendingDiscordLogin()

    @Test
    fun `opening the login is not leaving it`() {
        assertFalse(login.onScreenShown())
    }

    @Test
    fun `coming back without an answer leaves the login`() {
        login.onScreenShown()

        assertTrue(login.onScreenShown())
    }

    @Test
    fun `an answer from another thread is seen while the browser returns to the app`() {
        login.onScreenShown()
        val answer = thread {
            Thread.sleep(200)
            login.onAnswer()
        }

        assertTimeoutPreemptively(Duration.ofSeconds(5)) {
            // A tight loop: without a visible write it would keep reading the old value.
            while (login.onScreenShown()) Unit
        }
        answer.join()
        assertFalse(login.onScreenShown())
    }
}
