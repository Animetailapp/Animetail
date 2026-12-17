package eu.kanade.tachiyomi.ui.player.cast.dlna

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
}
