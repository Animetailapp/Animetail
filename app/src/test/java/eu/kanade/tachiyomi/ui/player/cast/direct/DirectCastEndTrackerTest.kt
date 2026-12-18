package eu.kanade.tachiyomi.ui.player.cast.direct

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DirectCastEndTrackerTest {

    private val tracker = DirectCastEndTracker()

    private fun play(contentId: String) = tracker.isEnd(contentId, ended = false, failed = false)
    private fun finish(contentId: String) = tracker.isEnd(contentId, ended = true, failed = false)

    @Test
    fun `a loaded video stays active while the receiver still reports idle`() {
        tracker.onLoad(VIDEO)
        finish(VIDEO)

        assertTrue(tracker.isLoadedVideoActive)
    }

    @Test
    fun `a video is no longer active once its end arrives`() {
        tracker.onLoad(VIDEO)
        play(VIDEO)
        finish(VIDEO)

        assertFalse(tracker.isLoadedVideoActive)
    }

    @Test
    fun `an end is reported once per load`() {
        tracker.onLoad(VIDEO)
        play(VIDEO)

        assertTrue(finish(VIDEO))
        assertFalse(finish(VIDEO))
    }

    @Test
    fun `replaying the same video reports its end again`() {
        tracker.onLoad(VIDEO)
        play(VIDEO)
        finish(VIDEO)

        // Same content id, and receivers may keep the media session id too.
        tracker.onLoad(VIDEO)
        play(VIDEO)

        assertTrue(finish(VIDEO))
    }

    @Test
    fun `resuming a stopped video reports its next end`() {
        tracker.onLoad(VIDEO)
        play(VIDEO)
        assertTrue(tracker.isEnd(VIDEO, ended = true, failed = false))

        tracker.onLoad(VIDEO)
        play(VIDEO)

        assertTrue(finish(VIDEO))
    }

    @Test
    fun `the last status of the previous video doesn't end the new load`() {
        tracker.onLoad(VIDEO)
        play(VIDEO)
        tracker.onLoad(NEXT_VIDEO)

        assertFalse(finish(VIDEO))
        assertFalse(finish(NEXT_VIDEO))
        play(NEXT_VIDEO)
        assertTrue(finish(NEXT_VIDEO))
    }

    @Test
    fun `a load that fails right away is reported`() {
        tracker.onLoad(VIDEO)

        assertTrue(tracker.isEnd(VIDEO, ended = true, failed = true))
    }

    @Test
    fun `nothing is reported before a load`() {
        assertFalse(tracker.isEnd(VIDEO, ended = true, failed = true))
    }

    private companion object {
        const val VIDEO = "http://192.168.1.2:8080/a.mp4"
        const val NEXT_VIDEO = "http://192.168.1.2:8080/b.mp4"
    }
}
