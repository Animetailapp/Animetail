package eu.kanade.tachiyomi.ui.player.preview

import androidx.compose.ui.graphics.ImageBitmap
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SeekFramePreviewsTest {

    private class FakeDecoder : SeekFrameDecoder {
        val asked = mutableListOf<Int>()
        val frames = mutableMapOf<Int, ImageBitmap>()
        var gate: CompletableDeferred<Unit>? = null
        var fails = false
        var released = 0
        var closed = false

        override suspend fun frameAt(source: SeekFrameSource, seconds: Int): ImageBitmap? {
            asked += seconds
            gate?.await()
            return if (fails) null else frames.getOrPut(seconds) { mockk() }
        }

        override fun release() {
            released++
        }

        override fun close() {
            closed = true
        }
    }

    private val decoder = FakeDecoder()

    private fun TestScope.previews(source: SeekFrameSource? = LOCAL) =
        SeekFramePreviews(decoder, backgroundScope, StandardTestDispatcher(testScheduler)).also { it.setSource(source) }

    @Test
    fun `positions passed while a frame is decoded are skipped`() = runTest {
        val previews = previews()
        decoder.gate = CompletableDeferred()
        previews.show(10f)
        runCurrent()
        listOf(20f, 30f, 40f).forEach(previews::show)
        decoder.gate!!.complete(Unit)
        runCurrent()

        assertEquals(listOf(10, 40), decoder.asked)
        assertSame(decoder.frames[40], previews.frame.value)
    }

    @Test
    fun `going back to a decoded position shows its frame at once`() = runTest {
        val previews = previews()
        previews.show(10f)
        runCurrent()
        previews.show(100f)
        runCurrent()
        previews.show(11f)

        assertSame(decoder.frames[10], previews.frame.value)
        runCurrent()
        assertEquals(listOf(10, 100), decoder.asked)
    }

    @Test
    fun `a late frame doesn't replace the known frame of where the finger is now`() = runTest {
        val previews = previews()
        previews.show(10f)
        runCurrent()
        decoder.gate = CompletableDeferred()
        previews.show(100f)
        runCurrent()
        previews.show(10f)
        decoder.gate!!.complete(Unit)
        runCurrent()

        assertSame(decoder.frames[10], previews.frame.value)
    }

    @Test
    fun `a frame decoded after the finger was lifted isn't shown`() = runTest {
        val previews = previews()
        decoder.gate = CompletableDeferred()
        previews.show(10f)
        runCurrent()
        previews.hide()
        decoder.gate!!.complete(Unit)
        runCurrent()

        assertNull(previews.frame.value)
    }

    @Test
    fun `a frame of the previous video is neither shown nor kept for the next one`() = runTest {
        val previews = previews()
        decoder.gate = CompletableDeferred()
        previews.show(10f)
        runCurrent()
        previews.setSource(LOCAL.copy(url = "/next.mkv"))
        previews.show(10f)
        decoder.gate!!.complete(Unit)
        decoder.gate = null
        runCurrent()

        assertEquals(listOf(10, 10), decoder.asked)
        assertNotNull(previews.frame.value)
    }

    @Test
    fun `an online video downloads only where the finger slows down`() = runTest {
        val previews = previews(ONLINE)
        listOf(60f, 120f, 180f).forEach {
            previews.show(it)
            advanceTimeBy(30)
        }
        advanceTimeBy(1_000)

        assertEquals(listOf(180), decoder.asked)
    }

    @Test
    fun `a video that can't be decoded is given up on until the next one`() = runTest {
        val previews = previews()
        decoder.fails = true
        (1..10).forEach {
            previews.show(it * 10f)
            runCurrent()
        }
        assertEquals(3, decoder.asked.size)

        decoder.fails = false
        previews.setSource(LOCAL.copy(url = "/next.mkv"))
        previews.show(10f)
        runCurrent()
        assertNotNull(previews.frame.value)
    }

    @Test
    fun `the video is let go when nobody seeks, and opened again after`() = runTest {
        val previews = previews()
        previews.show(10f)
        runCurrent()
        previews.hide()
        advanceTimeBy(60_000)
        assertEquals(1, decoder.released)

        previews.show(50f)
        runCurrent()
        assertSame(decoder.frames[50], previews.frame.value)
    }

    @Test
    fun `leaving the player closes the decoder`() = runTest {
        previews()
        runCurrent()
        backgroundScope.cancel()
        runCurrent()

        assertEquals(true, decoder.closed)
    }

    private companion object {
        val LOCAL = SeekFrameSource("/episode.mkv")
        val ONLINE = SeekFrameSource("https://host.example/episode.m3u8")
    }
}
