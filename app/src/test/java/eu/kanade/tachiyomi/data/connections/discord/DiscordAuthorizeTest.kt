package eu.kanade.tachiyomi.data.connections.discord

import android.util.Base64
import android.util.Log
import com.discord.socialsdk.AuthenticationClientCallback
import com.discord.socialsdk.NativeCalls
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicBoolean

class DiscordAuthorizeTest {

    private val loginUrl = slot<String>()
    private val sdkCallback = slot<AuthenticationClientCallback>()
    private val events = mutableListOf<String>()

    @BeforeEach
    fun setUp() {
        mockkStatic(Log::class, Base64::class, NativeCalls::class)
        every { Log.i(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Base64.encodeToString(any(), any()) } returns "encoded"
        every { NativeCalls.authorize(capture(loginUrl), capture(sdkCallback)) } returns true

        mockkObject(DiscordRpcManager, recordPrivateCalls = true)
        every {
            DiscordRpcManager["exchangeCodeForToken"](
                any<String>(),
                any<String>(),
                any<
                    (
                        Boolean,
                    ) -> Unit,
                    >(),
            )
        } returns
            Unit
        setInitialized(true)

        DiscordRpcManager.authorize(onAnswer = { events += "answer" }) { success -> events += "complete $success" }
    }

    @AfterEach
    fun tearDown() {
        setInitialized(false)
        unmockkAll()
    }

    @Test
    fun `asks Discord to come back to the address the app listens to`() {
        assertTrue(Regex("""[?&]redirect_uri=discord-\d+:///authorize/callback&""").containsMatchIn(loginUrl.captured))
    }

    @Test
    fun `nothing is reported while the user is still in the login`() {
        assertEquals(emptyList<String>(), events)
    }

    @Test
    fun `an accepted login exchanges the code and stays open meanwhile`() {
        sdkCallback.captured.onAuthorizationComplete(null, "code", null)

        assertEquals(listOf("answer"), events)
        verify(exactly = 1) {
            DiscordRpcManager["exchangeCodeForToken"]("code", "encoded", any<(Boolean) -> Unit>())
        }
    }

    @Test
    fun `a rejected login ends without exchanging anything`() {
        sdkCallback.captured.onAuthorizationComplete("access_denied", null, null)

        assertEquals(listOf("answer", "complete false"), events)
        verifyNoExchange()
    }

    @Test
    fun `an answer without a code ends the login`() {
        sdkCallback.captured.onAuthorizationComplete(null, "", null)

        assertEquals(listOf("answer", "complete false"), events)
        verifyNoExchange()
    }

    @Test
    fun `only the first answer counts`() {
        sdkCallback.captured.onAuthorizationComplete("access_denied", null, null)
        sdkCallback.captured.onAuthorizationComplete(null, "code", null)

        assertEquals(listOf("answer", "complete false"), events)
        verifyNoExchange()
    }

    private fun verifyNoExchange() {
        verify(exactly = 0) {
            DiscordRpcManager["exchangeCodeForToken"](any<String>(), any<String>(), any<(Boolean) -> Unit>())
        }
    }

    /** The real start needs the native library. */
    private fun setInitialized(initialized: Boolean) {
        val field = DiscordRpcManager::class.java.getDeclaredField("initialized").apply { isAccessible = true }
        (field.get(DiscordRpcManager) as AtomicBoolean).set(initialized)
    }
}
