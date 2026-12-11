package eu.kanade.tachiyomi.ui.player.cast

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Av1DetectionTest {

    @Test
    fun `master playlist with only AV1 variants is AV1`() {
        val playlist = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=900000,CODECS="av01.0.08M.08,mp4a.40.2"
            720.m3u8
        """.trimIndent()
        assertTrue(Av1Detection.declaredInPlaylist(playlist))
    }

    @Test
    fun `master playlist with an H264 variant is not AV1`() {
        val playlist = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=900000,CODECS="av01.0.08M.08,mp4a.40.2"
            av1.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=800000,CODECS="avc1.64001f,mp4a.40.2"
            h264.m3u8
        """.trimIndent()
        assertFalse(Av1Detection.declaredInPlaylist(playlist))
    }

    @Test
    fun `init segment url resolves against the playlist`() {
        val playlist = """
            #EXTM3U
            #EXT-X-MAP:URI="init.html"
            #EXTINF:10,
            000.html
        """.trimIndent()
        assertEquals(
            "https://host/segs/id/init.html".toHttpUrl(),
            Av1Detection.initSegmentUrl(playlist, "https://host/segs/id/index.m3u8".toHttpUrl()),
        )
    }

    @Test
    fun `init segment with an av01 sample entry is AV1`() {
        val bytes = byteArrayOf(0, 0, 0, 24) + "stsd".toByteArray() + byteArrayOf(0, 0) + "av01".toByteArray()
        assertTrue(Av1Detection.isAv1InitSegment(bytes))
        assertFalse(Av1Detection.isAv1InitSegment(byteArrayOf(0, 0) + "avc1".toByteArray()))
    }
}
