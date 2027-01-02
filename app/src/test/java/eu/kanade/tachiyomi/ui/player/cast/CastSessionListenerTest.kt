package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import android.text.TextUtils
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManager
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.CastManager.CastState
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CastSessionListenerTest {

    // The Cast SDK calls these Android statics while its classes load, and the android.jar stubs throw.
    @BeforeEach
    fun mockAndroidStatics() {
        mockkStatic(SystemClock::class, TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        every { SystemClock.elapsedRealtime() } returns 0L
    }

    @AfterEach
    fun unmockAndroidStatics() {
        unmockkStatic(SystemClock::class, TextUtils::class)
    }

    @Test
    fun `a late resume failure leaves a newer connection alone`() {
        val replacedSession = mockk<CastSession>()
        val newSession = mockk<CastSession>()
        val staleSessions = StaleCastSessions<CastSession>()
        var disconnected = false
        val castManager = mockk<CastManager> {
            every { onSessionEnded(any(), any()) } answers {
                val failed = firstArg<CastSession?>()
                disconnected = failed == null ||
                    staleSessions.endDisconnects(failed, CastState.CONNECTED, connected = newSession)
            }
        }

        CastSessionListener(castManager).onSessionResumeFailed(replacedSession, 0)

        disconnected shouldBe false
    }

    @Test
    fun `a session ended before picking a device leaves the connection in progress alone`() {
        val staleSession = mockk<CastSession> {
            every { isConnected } returns false
            every { isConnecting } returns false
        }
        var knownWhenEnded = false
        val sessionManager = mockk<SessionManager> {
            every { currentCastSession } returns staleSession
            every { endCurrentSession(false) } answers {
                knownWhenEnded = !staleCastSessions.endDisconnects(staleSession, CastState.CONNECTING, connected = null)
            }
        }

        sessionManager.endStaleSession()

        knownWhenEnded shouldBe true
        staleCastSessions.endDisconnects(staleSession, CastState.CONNECTING, connected = null) shouldBe false
    }

    @Test
    fun `only a disconnect by the user gives the video and the queue up`() {
        val session = mockk<CastSession>()
        val drops = mutableListOf<Boolean>()
        val castManager = mockk<CastManager> { every { onSessionEnded(session, capture(drops)) } returns Unit }
        val listener = CastSessionListener(castManager)

        listener.onSessionEnding(session)
        listener.onSessionEnded(session, 0)
        listener.onSessionEnded(session, 0)
        listener.onSessionEnding(session)
        listener.onSessionEnded(session, 7)

        drops shouldBe listOf(false, true, true)
    }
}
