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

        sessions.endDisconnects(staleSession, CastState.CONNECTING) shouldBe false
    }

    @Test
    fun `a session that ends on its own disconnects`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(otherSession, CastState.CONNECTING) shouldBe true
        sessions.endDisconnects(otherSession, CastState.CONNECTED) shouldBe true
    }

    @Test
    fun `a stale session is only ignored once`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)
        sessions.endDisconnects(staleSession, CastState.CONNECTING)

        sessions.endDisconnects(staleSession, CastState.CONNECTING) shouldBe true
    }

    @Test
    fun `a stale session ending after the new connection gave up disconnects`() {
        val sessions = StaleCastSessions<Any>()
        sessions.markEnding(staleSession)

        sessions.endDisconnects(staleSession, CastState.DISCONNECTED) shouldBe true
    }
}
