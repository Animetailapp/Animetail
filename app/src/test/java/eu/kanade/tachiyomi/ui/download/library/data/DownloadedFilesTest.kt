package eu.kanade.tachiyomi.ui.download.library.data

import android.net.Uri
import com.hippo.unifile.UniFile
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DownloadedFilesTest {
    @BeforeEach
    fun setUp() {
        mockkStatic(Uri::class)
        every { Uri.fromFile(any()) } answers {
            val file = firstArg<File>()
            mockk { every { path } returns file.path }
        }
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(Uri::class)
    }

    @Test
    fun `episode storage includes complete videos and excludes temporary folders`(@TempDir root: File) = runTest {
        root.resolve("Episode 01.mp4").writeBytes(ByteArray(11))
        root.resolve("Episode 02").apply { mkdir() }.resolve("video.mkv").writeBytes(ByteArray(23))
        root.resolve("Episode 03_tmp").apply { mkdir() }.resolve("partial.mp4").writeBytes(ByteArray(55))
        root.resolve("cover.jpg").writeBytes(ByteArray(41))

        val files = readDownloadedFiles(UniFile.fromFile(root), anime = true, includeDetails = false)

        assertEquals(34L, files?.bytes)
    }

    @Test
    fun `chapter folder and archive sizes can be matched to original names`(@TempDir root: File) = runTest {
        root.resolve("Chapter 01.cbz").writeBytes(ByteArray(15))
        root.resolve("Chapter 02").apply { mkdir() }.resolve("01.png").writeBytes(ByteArray(8))
        root.resolve("Chapter 03_tmp").apply { mkdir() }.resolve("01.png").writeBytes(ByteArray(45))

        val files = readDownloadedFiles(UniFile.fromFile(root), anime = false, includeDetails = true)

        assertEquals(23L, files?.bytes)
        assertEquals(15L, files?.byName?.get("chapter 01.cbz")?.bytes)
        assertEquals(8L, files?.byName?.get("Chapter 02")?.bytes)
    }
}
