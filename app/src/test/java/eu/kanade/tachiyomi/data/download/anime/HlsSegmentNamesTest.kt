package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class HlsSegmentNamesTest {

    /**
     * Answers like ffprobe does: only the HLS demuxer knows extension_picky, and a playlist whose
     * segments are named after other file types can't be read without it.
     */
    private class FakeFFprobe(private val formatName: String, private val pickySegments: Boolean = false) {
        val calls = mutableListOf<String>()

        fun run(inputOptions: String): String {
            calls += inputOptions
            val allowsAnyName = HlsSegmentNames.ALLOW_ANY in inputOptions
            if (allowsAnyName && formatName != "hls") error("Option extension_picky not found.")
            if (pickySegments && !allowsAnyName) error("Invalid data found when processing input")
            return formatName
        }
    }

    @Test
    fun `an mp4 input is probed once without the option`() = runTest {
        val ffprobe = FakeFFprobe("mov,mp4,m4a,3gp,3g2,mj2")

        assertEquals("mov,mp4,m4a,3gp,3g2,mj2", HlsSegmentNames.probe(ffprobe::run))
        assertEquals(listOf(""), ffprobe.calls)
    }

    @Test
    fun `an hls input with usual segment names is probed once without the option`() = runTest {
        val ffprobe = FakeFFprobe("hls")

        assertEquals("hls", HlsSegmentNames.probe(ffprobe::run))
        assertEquals(listOf(""), ffprobe.calls)
    }

    @Test
    fun `an hls input with segments named after other file types is probed again with the option`() = runTest {
        val ffprobe = FakeFFprobe("hls", pickySegments = true)

        assertEquals("hls", HlsSegmentNames.probe(ffprobe::run))
        assertEquals(listOf("", HlsSegmentNames.ALLOW_ANY), ffprobe.calls)
    }

    @Test
    fun `an unreadable input still fails`() = runTest {
        assertThrows<IllegalStateException> {
            HlsSegmentNames.probe<String> { error("Connection refused") }
        }
    }

    @Test
    fun `only hls inputs get the option in the download command`() {
        assertEquals(HlsSegmentNames.ALLOW_ANY, HlsSegmentNames.inputOptions(isHls = true))
        assertEquals("", HlsSegmentNames.inputOptions(isHls = false))
    }
}
