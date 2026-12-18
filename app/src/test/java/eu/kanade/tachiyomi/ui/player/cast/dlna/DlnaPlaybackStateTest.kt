package eu.kanade.tachiyomi.ui.player.cast.dlna

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DlnaPlaybackStateTest {

    private val media = DlnaMedia(title = "Anime", subtitle = "Episode 1", imageUrl = null)

    @Test
    fun `a playing or paused video keeps new episodes in the queue`() {
        assertTrue(DlnaPlayback.State(media = media, transportState = "PLAYING").hasActiveVideo)
        assertTrue(DlnaPlayback.State(media = media, transportState = "PAUSED_PLAYBACK").hasActiveVideo)
        assertTrue(DlnaPlayback.State(busy = true).hasActiveVideo)
    }

    @Test
    fun `an ended, stopped or failed video leaves the renderer free`() {
        assertFalse(DlnaPlayback.State().hasActiveVideo)
        assertFalse(DlnaPlayback.State(media = media, transportState = "STOPPED").hasActiveVideo)
        assertFalse(DlnaPlayback.State(media = media, transportState = "NO_MEDIA_PRESENT").hasActiveVideo)
        assertFalse(DlnaPlayback.State(media = media, transportState = "PLAYING", failed = true).hasActiveVideo)
    }
}
