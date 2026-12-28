package eu.kanade.tachiyomi.ui.player.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class StartSeekPrecisionTest {

    private val startSeekPrecision = StartSeekPrecision()

    @Test
    fun `only the loaded file starts at a keyframe`() {
        val options = startSeekPrecision.keyframeOptions { "default" }

        assertEquals(listOf("hr-seek" to "no"), options)
        assertEquals("default", startSeekPrecision.usual)
    }

    @Test
    fun `a video that never started doesn't replace the usual precision`() {
        startSeekPrecision.keyframeOptions { "absolute" }

        val options = startSeekPrecision.keyframeOptions { "no" }

        assertEquals(listOf("hr-seek" to "no"), options)
        assertEquals("absolute", startSeekPrecision.usual)
    }

    @Test
    fun `nothing changes when the precision can't be read`() {
        assertEquals(emptyList<Pair<String, String>>(), startSeekPrecision.keyframeOptions { null })
        assertNull(startSeekPrecision.usual)
    }
}
