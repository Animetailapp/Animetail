package eu.kanade.tachiyomi.ui.player.cast.dlna

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DlnaContentFeaturesTest {

    @Test
    fun `HLS is seeked by time only`() {
        assertTrue(DlnaContentFeatures.protocolInfo("application/x-mpegURL").contains("DLNA.ORG_OP=10"))
        assertTrue(DlnaContentFeatures.protocolInfo("application/vnd.apple.mpegurl").contains("DLNA.ORG_OP=10"))
    }

    @Test
    fun `progressive video keeps the flags for seeking`() {
        assertTrue(DlnaContentFeatures.protocolInfo("video/mp4").contains("DLNA.ORG_OP=01"))
    }

    @Test
    fun `response headers advertise the seek mode of protocolInfo`() {
        listOf("application/vnd.apple.mpegurl", "application/x-mpegURL", "video/mp4").forEach { mimeType ->
            val field = DlnaContentFeatures.protocolInfo(mimeType).substringAfter("$mimeType:")
            assertEquals(field, DlnaContentFeatures.responseHeaders(mimeType)["contentFeatures.dlna.org"])
        }
    }

    @Test
    fun `HLS response headers allow time seeking only`() {
        val headers = DlnaContentFeatures.responseHeaders("application/vnd.apple.mpegurl")
        val features = headers.getValue("contentFeatures.dlna.org")
        assertTrue(features.contains("DLNA.ORG_OP=10"))
    }

    @Test
    fun `progressive video response headers allow byte seeking`() {
        val features = DlnaContentFeatures.responseHeaders("video/mp4").getValue("contentFeatures.dlna.org")
        assertTrue(features.contains("DLNA.ORG_OP=01"))
    }
}
