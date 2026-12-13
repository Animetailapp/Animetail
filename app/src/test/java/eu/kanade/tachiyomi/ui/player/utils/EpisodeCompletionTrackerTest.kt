package eu.kanade.tachiyomi.ui.player.utils

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EpisodeCompletionTrackerTest {

    private val tracker = EpisodeCompletionTracker()

    @Test
    fun `an episode completes once while it stays loaded`() {
        tracker.onEpisodeLoaded(EPISODE_A)

        assertTrue(tracker.complete(EPISODE_A))
        assertFalse(tracker.complete(EPISODE_A))
    }

    @Test
    fun `reloading the completed episode keeps it completed`() {
        tracker.onEpisodeLoaded(EPISODE_A)
        tracker.complete(EPISODE_A)

        tracker.onEpisodeLoaded(EPISODE_A)

        assertFalse(tracker.complete(EPISODE_A))
    }

    @Test
    fun `returning to a completed episode without completing the other one completes it again`() {
        tracker.onEpisodeLoaded(EPISODE_A)
        tracker.complete(EPISODE_A)

        tracker.onEpisodeLoaded(EPISODE_B)
        tracker.onEpisodeLoaded(EPISODE_A)

        assertTrue(tracker.complete(EPISODE_A))
    }

    @Test
    fun `the next episode completes after the previous one`() {
        tracker.onEpisodeLoaded(EPISODE_A)
        tracker.complete(EPISODE_A)

        tracker.onEpisodeLoaded(EPISODE_B)

        assertTrue(tracker.complete(EPISODE_B))
    }

    private companion object {
        const val EPISODE_A = 1L
        const val EPISODE_B = 2L
    }
}
