package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Video
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VideoOptionPriorityTest {

    private val titles = listOf("[Sub] 1080p", "[Sub] 720p", "[Dub] 1080p", "[Dub] 360p")

    @Test
    fun `lists audio options first, then qualities from the highest`() {
        assertEquals(listOf("Sub", "Dub", "1080p", "720p", "360p"), VideoOptionPriority.optionsOf(titles))
    }

    @Test
    fun `reads the audio from tags written in different ways`() {
        assertEquals("Dub", VideoOptionPriority.audioOf("HD-1 (dub) - Video"))
        assertEquals("Sub", VideoOptionPriority.audioOf("SUB HLS"))
        assertEquals(null, VideoOptionPriority.audioOf("Subtitled"))
    }

    @Test
    fun `orders by audio, then by quality`() {
        val sorted = VideoOptionPriority("Dub, 360p, 1080p").sort(videos(titles))

        assertEquals(listOf("[Dub] 360p", "[Dub] 1080p", "[Sub] 1080p", "[Sub] 720p"), sorted.map { it.videoTitle })
    }

    @Test
    fun `videos with a disabled option go last`() {
        val sorted = VideoOptionPriority("", "Sub").sort(videos(titles))

        assertEquals(listOf("[Dub] 1080p", "[Dub] 360p", "[Sub] 1080p", "[Sub] 720p"), sorted.map { it.videoTitle })
    }

    @Test
    fun `a saved order drops the extension's preferred mark`() {
        val videos = listOf(Video(videoTitle = "[Sub] 1080p", preferred = true), Video(videoTitle = "[Dub] 1080p"))

        val sorted = VideoOptionPriority("Dub").sort(videos)

        assertEquals(listOf(false, false), sorted.map { it.preferred })
        assertEquals("[Dub] 1080p", sorted.first().videoTitle)
    }

    @Test
    fun `no saved order keeps the extension's order`() {
        val videos = videos(titles)

        assertEquals(videos, VideoOptionPriority("").sort(videos))
    }

    private fun videos(titles: List<String>) = titles.map {
        Video(videoUrl = "https://cdn.example/$it", videoTitle = it)
    }
}
