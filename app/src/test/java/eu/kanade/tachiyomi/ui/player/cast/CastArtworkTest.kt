package eu.kanade.tachiyomi.ui.player.cast

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CastArtworkTest {

    private val customCover = CastArtwork.OnDevice("file:///data/covers/custom/abc", version = 42)

    @Test
    fun `a custom cover wins over the source's`() {
        assertEquals(customCover, CastArtwork.of("https://example.org/cover.jpg", 7, customCover))
        assertEquals(customCover, CastArtwork.of(null, 0, customCover))
    }

    @Test
    fun `a web cover is sent as it is`() {
        assertEquals(
            CastArtwork.Web("https://example.org/cover.jpg"),
            CastArtwork.of(" https://example.org/cover.jpg ", 7, null),
        )
        assertEquals(CastArtwork.Web("HTTP://example.org/c.png"), CastArtwork.of("HTTP://example.org/c.png", 7, null))
    }

    @Test
    fun `covers of local anime are files on the phone`() {
        assertEquals(
            CastArtwork.OnDevice("content://com.android.externalstorage/tree/cover.jpg", 7),
            CastArtwork.of("content://com.android.externalstorage/tree/cover.jpg", 7, null),
        )
        assertEquals(
            CastArtwork.OnDevice("file:/storage/emulated/0/Animetail/local/My%20Show/cover.jpg", 7),
            CastArtwork.of("/storage/emulated/0/Animetail/local/My Show/cover.jpg", 7, null),
        )
    }

    @Test
    fun `no cover at all gives none`() {
        assertNull(CastArtwork.of(null, 0, null))
        assertNull(CastArtwork.of("  ", 0, null))
    }

    @Test
    fun `the phone loads every cover directly`() {
        assertEquals("https://example.org/cover.jpg", CastArtwork.Web("https://example.org/cover.jpg").localModel)
        assertEquals(customCover.uri, customCover.localModel)
    }
}
