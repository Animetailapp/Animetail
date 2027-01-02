package eu.kanade.tachiyomi.data.download.anime

import android.text.TextUtils
import com.hippo.unifile.UniFile
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

class KeptOriginalVideoTest {

    @TempDir
    lateinit var dir: File

    @BeforeEach
    fun beforeEach() {
        // RawFile uses TextUtils.isEmpty, which is a stub in local unit tests.
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
    }

    @AfterEach
    fun afterEach() {
        unmockkStatic(TextUtils::class)
    }

    @Test
    fun `names the kept original after the video`() {
        assertEquals("Show - Episode 1.original.mkv", KeptOriginalVideo.nameFor("Show - Episode 1.mkv"))
        assertEquals("Show - Episode 1.original.mp4", KeptOriginalVideo.nameFor("Show - Episode 1.mp4"))
    }

    @Test
    fun `tells the kept original from the conversion`() {
        assertTrue(KeptOriginalVideo.isKeptOriginal("Show - Episode 1.original.mkv"))
        assertFalse(KeptOriginalVideo.isKeptOriginal("Show - Episode 1.mp4"))
        assertFalse(KeptOriginalVideo.isKeptOriginal("Show - Episode 1.mkv"))
    }

    @Test
    fun `replaces the video with its conversion`() {
        write("Episode 1.mkv" to "original", "Episode 1.converted.tmp" to "converted")

        KeptOriginalVideo.replace(file("Episode 1.mkv"), file("Episode 1.converted.tmp"), "Episode 1.mkv")

        assertEquals(mapOf("Episode 1.mkv" to "converted", "Episode 1.original.mkv" to "original"), files())
    }

    @Test
    fun `the original gets its name back when the conversion can't take its place`() {
        write("Episode 1.mkv" to "original", "Episode 1.converted.tmp" to "converted")
        val converted = file("Episode 1.converted.tmp")
        File(dir, "Episode 1.converted.tmp").delete()

        assertThrows<IOException> {
            KeptOriginalVideo.replace(file("Episode 1.mkv"), converted, "Episode 1.mp4")
        }

        assertEquals(mapOf("Episode 1.mkv" to "original"), files())
    }

    @Test
    fun `going back to the original only deletes the conversion`() {
        for (conversion in listOf("Episode 1.mkv", "Episode 1.mp4")) {
            write(conversion to "converted", "Episode 1.original.mkv" to "original")

            assertTrue(KeptOriginalVideo.keepOnly(UniFile.fromFile(dir)!!, KeptVideo.ORIGINAL))

            assertEquals(mapOf("Episode 1.mkv" to "original"), files())
        }
    }

    @Test
    fun `keeping the conversion only deletes the original`() {
        write("Episode 1.mp4" to "converted", "Episode 1.original.mkv" to "original")

        assertTrue(KeptOriginalVideo.keepOnly(UniFile.fromFile(dir)!!, KeptVideo.CONVERTED))

        assertEquals(mapOf("Episode 1.mp4" to "converted"), files())
    }

    private fun write(vararg files: Pair<String, String>) = files.forEach { (name, text) ->
        File(dir, name).writeText(text)
    }

    private fun file(name: String): UniFile = UniFile.fromFile(File(dir, name))!!

    private fun files(): Map<String, String> = dir.listFiles()!!.associate { it.name to it.readText() }
}
