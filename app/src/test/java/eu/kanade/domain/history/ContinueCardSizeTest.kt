package eu.kanade.domain.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ContinueCardSizeTest {

    @Test
    fun `phone poster takes about half of the width`() {
        val size = continueCardSize(listWidthDp = 400f, maxHeightDp = 620f)

        assertEquals(ContinueCardShape.Poster, size.shape)
        assertEquals(192f, size.widthDp, 0.01f)
        assertEquals(288f, size.heightDp, 0.01f)
    }

    @Test
    fun `tablet poster is capped`() {
        assertEquals(210f, continueCardSize(listWidthDp = 720f, maxHeightDp = 1000f).widthDp, 0.01f)
    }

    @Test
    fun `phone in landscape gets a wide card as tall as the room left`() {
        val size = continueCardSize(listWidthDp = 720f, maxHeightDp = 230f)

        assertEquals(ContinueCardShape.Wide, size.shape)
        assertEquals(230f, size.heightDp, 0.01f)
        assertEquals(230f * 16f / 9f, size.widthDp, 0.01f)
    }

    @Test
    fun `wide card keeps room for its info on a very short screen`() {
        val size = continueCardSize(listWidthDp = 720f, maxHeightDp = 120f)

        assertEquals(176f, size.heightDp, 0.01f)
        assertEquals(176f * 16f / 9f, size.widthDp, 0.01f)
    }

    @Test
    fun `wide card leaves the neighbors room to peek`() {
        assertEquals(500f * 0.85f, continueCardSize(listWidthDp = 500f, maxHeightDp = 260f).widthDp, 0.01f)
    }

    @Test
    fun `narrow short list shrinks the poster to fit`() {
        val size = continueCardSize(listWidthDp = 360f, maxHeightDp = 240f)

        assertEquals(ContinueCardShape.Poster, size.shape)
        assertEquals(160f, size.widthDp, 0.01f)
        assertEquals(240f, size.heightDp, 0.01f)
    }
}
