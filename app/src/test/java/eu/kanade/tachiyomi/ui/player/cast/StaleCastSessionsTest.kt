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
    fun `a stale session is only ignored once`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)
        sessions.endDisconnects(staleSession, CastState.CONNECTING, connected = null)

        sessions.endDisconnects(staleSession, CastState.CONNECTING, connected = null) shouldBe true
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
    fun `a stale session ending before the new one is listed leaves it alone`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(staleSession, CastState.CONNECTED, connected = null) shouldBe false
    }

    @Test
    fun `a replaced session is ignored by the managers that did not end it`() {
        val sessions = StaleCastSessions<Any>()

        sessions.endDisconnects(staleSession, CastState.CONNECTED, connected = otherSession) shouldBe false
    }
}
