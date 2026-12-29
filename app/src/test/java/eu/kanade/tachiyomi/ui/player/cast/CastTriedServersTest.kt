package eu.kanade.tachiyomi.ui.player.cast

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class CastTriedServersTest {

    @AfterEach
    fun tearDown() = CastTriedServers.forget(EPISODE_ID)

    @Test
    fun `an episode refused in AV1 skips the retry on the same server`() {
        CastTriedServers.refuseAv1(EPISODE_ID)

        assertEquals(1, CastTriedServers.nextRetry(EPISODE_ID))
    }

    @Test
    fun `another AV1 refusal doesn't give retries back`() {
        repeat(3) { CastTriedServers.nextRetry(EPISODE_ID) }

        CastTriedServers.refuseAv1(EPISODE_ID)

        assertEquals(3, CastTriedServers.nextRetry(EPISODE_ID))
    }

    @Test
    fun `sending the episode by hand allows AV1 again`() {
        CastTriedServers.refuseAv1(EPISODE_ID)

        CastTriedServers.forget(EPISODE_ID)

        assertFalse(CastTriedServers.refusedAv1(EPISODE_ID))
        assertFalse(CastTriedServers.wasRetried(EPISODE_ID))
    }

    private companion object {
        const val EPISODE_ID = 7L
    }
}
