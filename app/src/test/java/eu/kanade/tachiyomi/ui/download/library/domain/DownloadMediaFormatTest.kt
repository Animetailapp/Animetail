package eu.kanade.tachiyomi.ui.download.library.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DownloadMediaFormatTest {

    @Test
    fun `video quality is named after the closest height class below`() {
        assertEquals(VideoQuality.UltraHd4k, videoQuality(2160))
        assertEquals(VideoQuality.UltraHd4k, videoQuality(4320))
        assertEquals(VideoQuality.Progressive(1440), videoQuality(1600))
        assertEquals(VideoQuality.Progressive(1080), videoQuality(1080))
        assertEquals(VideoQuality.Progressive(720), videoQuality(900))
        assertEquals(VideoQuality.Progressive(480), videoQuality(480))
    }

    @Test
    fun `video below the lowest class keeps its own height`() {
        assertEquals(VideoQuality.Progressive(360), videoQuality(360))
    }

    @Test
    fun `bitrates from one megabit are shown in megabits and the rest in kilobits`() {
        assertEquals(MediaBitrate(2.5, BitrateUnit.MegabitsPerSecond), mediaBitrate(2_500_000))
        assertEquals(MediaBitrate(1.0, BitrateUnit.MegabitsPerSecond), mediaBitrate(1_000_000))
        assertEquals(MediaBitrate(999.0, BitrateUnit.KilobitsPerSecond), mediaBitrate(999_000))
    }

    @Test
    fun `sample rates are given in kilohertz`() {
        assertEquals(44.1, sampleRateKilohertz(44_100), 0.0001)
        assertEquals(48.0, sampleRateKilohertz(48_000), 0.0001)
    }

    @Test
    fun `audio layout follows the channel count`() {
        assertEquals(AudioLayout.Mono, audioLayout(1))
        assertEquals(AudioLayout.Stereo, audioLayout(2))
        assertEquals(AudioLayout.Surround, audioLayout(6))
    }

    @Test
    fun `known codecs get their name and unknown ones the subtype of the mime`() {
        assertEquals("H.264 / AVC", mediaCodecName("video/avc"))
        assertEquals("VP9", mediaCodecName("VIDEO/VP9"))
        assertEquals("AAC", mediaCodecName("audio/mp4a-latm"))
        assertEquals("ac3", mediaCodecName("audio/ac3"))
    }
}
