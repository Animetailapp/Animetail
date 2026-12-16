package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.ui.player.CastManager.CastState
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StaleCastSessionsTest {

    private val staleSession = Any()
    private val otherSession = Any()

    @Test
    fun `ending a stale session keeps the new connection going`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(staleSession, CastState.CONNECTING, connected = null) shouldBe false
    }

    @Test
    fun `a session that ends on its own disconnects`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(otherSession, CastState.CONNECTING, connected = null) shouldBe true
        sessions.endDisconnects(otherSession, CastState.CONNECTED, connected = null) shouldBe true
    }

    @Test
    fun `every manager ignores the same stale session`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        repeat(2) {
            sessions.endDisconnects(staleSession, CastState.CONNECTING, connected = null) shouldBe false
        }
    }

    @Test
    fun `a stale session ending after the new connection gave up disconnects`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(staleSession, CastState.DISCONNECTED, connected = null) shouldBe true
    }

    @Test
    fun `a stale session ending once the new one is connected leaves it alone`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(staleSession, CastState.CONNECTED, connected = otherSession) shouldBe false
    }

    @Test
    fun `a stale session ending while the device picker is open disconnects`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(staleSession, CastState.CONNECTED, connected = null) shouldBe true
    }

    @Test
    fun `a replaced session is ignored by the managers that did not end it`() {
        val sessions = StaleCastSessions<Any>()

        sessions.endDisconnects(staleSession, CastState.CONNECTED, connected = otherSession) shouldBe false
    }

    @Test
    fun `isEnding reports whether a session was marked stale`() {
        val sessions = StaleCastSessions<Any>()
        sessions.isEnding(staleSession) shouldBe false

        sessions.markEnding(staleSession)

        sessions.isEnding(staleSession) shouldBe true
        sessions.isEnding(otherSession) shouldBe false
    }

    @Test
    fun `shouldStopCastProxy only stops when no session is taking over or active`() {
        CastProgressSync.shouldStopCastProxy(
            activeOtherGoogleSession = false,
            staleEnding = false,
            directSessionActive = false,
        ) shouldBe true

        CastProgressSync.shouldStopCastProxy(
            activeOtherGoogleSession = true,
            staleEnding = false,
            directSessionActive = false,
        ) shouldBe false

        CastProgressSync.shouldStopCastProxy(
            activeOtherGoogleSession = false,
            staleEnding = true,
            directSessionActive = false,
        ) shouldBe false

        CastProgressSync.shouldStopCastProxy(
            activeOtherGoogleSession = false,
            staleEnding = false,
            directSessionActive = true,
        ) shouldBe false
    }
}
