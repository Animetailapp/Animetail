package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.MediaStatus
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastItem
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastQueue
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.MutableStateFlow
import mihon.app.di.appGraph
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** Finding the next episode takes a while, and autoplay must not replace what the user did meanwhile. */
class CastStillEndedTest {

    @BeforeEach
    fun setUp() = mockkStatic(APP_GRAPH)

    @AfterEach
    fun tearDown() = unmockkStatic(APP_GRAPH)

    @Test
    fun `the device sits at the end of the episode`() {
        assertTrue(isStillEnded(media(PlayerState.IDLE)))
    }

    @Test
    fun `the device dropped the ended video from its status`() {
        assertTrue(isStillEnded(media = null))
    }

    @Test
    fun `the user plays the episode again`() {
        assertFalse(isStillEnded(media(PlayerState.PLAYING)))
    }

    @Test
    fun `the user started another episode`() {
        assertFalse(isStillEnded(media(PlayerState.IDLE), currentEpisodeId = 2))
    }

    @Test
    fun `the user pressed stop`() {
        assertFalse(isStillEnded(media(PlayerState.IDLE), stoppedAtSeconds = 60.0))
    }

    @Test
    fun `the user connected again`() {
        assertFalse(isStillEnded(media = null, currentEpisodeId = null))
    }

    private fun isStillEnded(
        media: MediaStatus?,
        currentEpisodeId: Long? = EPISODE_ID,
        stoppedAtSeconds: Double? = null,
    ): Boolean {
        val items = listOfNotNull(currentEpisodeId?.let { DirectCastItem(1, "{}", null, null, null, it) })
        val context = mockk<Context>()
        every { context.appGraph } returns mockk {
            every { directCastController } returns mockk {
                every { session } returns MutableStateFlow(mockk())
                every { state } returns MutableStateFlow(DirectCastState(media = media))
                every { queue } returns MutableStateFlow(DirectCastQueue(items, currentId = 1))
                every { this@mockk.stoppedAtSeconds } returns MutableStateFlow(stoppedAtSeconds)
            }
        }
        return CastProgressSync.isStillEnded(context, EPISODE_ID)
    }

    private fun media(playerState: PlayerState) = MediaStatus(
        mediaSessionId = 1,
        playerState = playerState,
        currentTimeSeconds = 0.0,
        durationSeconds = null,
        idleReason = null,
        activeTrackIds = emptyList(),
        title = null,
        subtitle = null,
        imageUrl = null,
        customData = null,
    )

    private companion object {
        const val APP_GRAPH = "mihon.app.di.AppGraphUtilsKt"
        const val EPISODE_ID = 1L
    }
}
