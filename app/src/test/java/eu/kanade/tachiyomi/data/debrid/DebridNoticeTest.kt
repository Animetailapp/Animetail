package eu.kanade.tachiyomi.data.debrid

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DebridNoticeTest {

    @Test
    fun `tells notices from videos whatever their version`() {
        assertEquals(DebridNotice.ACCESS_DENIED, noticeOf("https://torrentio.strem.fun/videos/failed_access_v3.mp4"))
        assertEquals(DebridNotice.DOWNLOADING, noticeOf("https://torrentio.strem.fun/videos/downloading_v4.mp4"))
        assertEquals(null, noticeOf("https://cdn.example/videos/episode_v2.mp4"))
        assertEquals(null, noticeOf("https://cdn.example/d/ABC/downloading_v3.mp4"))
        assertEquals(null, noticeOf("https://cdn.example/"))
    }

    @Test
    fun `tells the videos the service has from those it would download`() {
        assertTrue(DebridNotice.needsDownload("[RD download] Torrentio\n1080p"))
        assertFalse(DebridNotice.needsDownload("[RD+] Torrentio\n1080p"))
    }

    private fun noticeOf(url: String) = DebridNotice.of(url.toHttpUrl())
}
