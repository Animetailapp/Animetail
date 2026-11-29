package eu.kanade.tachiyomi.data.download.anime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

/**
 * The position the download queue's progress, speed and time left are computed from. It must follow
 * the video, not a subtitle cue FFmpeg's time jumped to, and never go negative.
 */
class DownloadedMediaMsTest {

    data class Case(
        val description: String,
        val videoFrames: Int,
        val frameRate: Double?,
        val ffmpegTimeMs: Double,
        val expected: Long,
    ) {
        override fun toString() = description
    }

    @ParameterizedTest
    @MethodSource("cases")
    fun `position follows the video frames written`(case: Case) {
        assertEquals(
            case.expected,
            downloadedMediaMs(case.videoFrames, case.frameRate, case.ffmpegTimeMs),
            case.description,
        )
    }

    companion object {
        @JvmStatic
        fun cases() = listOf(
            Case(
                "a late subtitle cue moved FFmpeg's time to 18:39, the video frames say 60 s",
                videoFrames = 1439,
                frameRate = 24000.0 / 1001,
                ffmpegTimeMs = 1_119_000.0,
                expected = 60_018,
            ),
            Case(
                "unknown frame rate: FFmpeg's time is all there is",
                videoFrames = 1439,
                frameRate = null,
                ffmpegTimeMs = 60_000.0,
                expected = 60_000,
            ),
            Case(
                "no video frame written yet: FFmpeg's time",
                videoFrames = 0,
                frameRate = 25.0,
                ffmpegTimeMs = 400.0,
                expected = 400,
            ),
            Case(
                "FFmpegKit's negative time before the first packet is written counts as nothing yet",
                videoFrames = 0,
                frameRate = 25.0,
                ffmpegTimeMs = -9.2e15,
                expected = 0,
            ),
        )
    }
}
