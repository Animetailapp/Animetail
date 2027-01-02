package eu.kanade.tachiyomi.data.download.anime

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ConvertedVideoCheckTest {

    private val original = ProbedMedia(
        durationSeconds = 1420.0,
        bitRate = null,
        streams = listOf(ProbedStream(0, "video", "hevc"), ProbedStream(1, "audio", "aac")),
    )
    private val decoded = ConvertedVideoCheck.FRAMES_PER_SAMPLE * 2

    @Test
    fun `a complete conversion is playable`() {
        assertTrue(ConvertedVideoCheck.isPlayable(original, original.copy(durationSeconds = 1419.2), decoded))
    }

    @Test
    fun `a frame lost seeking to the middle doesn't matter, losing the middle does`() {
        assertTrue(ConvertedVideoCheck.isPlayable(original, original, decoded - 1))
        assertFalse(ConvertedVideoCheck.isPlayable(original, original, ConvertedVideoCheck.FRAMES_PER_SAMPLE))
    }

    @Test
    fun `a truncated conversion is not`() {
        assertFalse(ConvertedVideoCheck.isPlayable(original, original.copy(durationSeconds = 700.0), decoded))
    }

    @Test
    fun `a conversion that lost an audio track or the video is not`() {
        val noAudio = original.copy(streams = original.streams.take(1))
        val noVideo = original.copy(streams = original.streams.drop(1))

        assertFalse(ConvertedVideoCheck.isPlayable(original, noAudio, decoded))
        assertFalse(ConvertedVideoCheck.isPlayable(original, noVideo, decoded))
    }

    @Test
    fun `a conversion whose frames don't decode is not`() {
        assertFalse(ConvertedVideoCheck.isPlayable(original, original, decodedFrames = 3))
        assertFalse(ConvertedVideoCheck.isPlayable(original, original, decodedFrames = null))
    }
}
