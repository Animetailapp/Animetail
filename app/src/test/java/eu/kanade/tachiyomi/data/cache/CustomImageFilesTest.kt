package eu.kanade.tachiyomi.data.cache

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class CustomImageFilesTest {

    @Test
    fun `written image exists until deleted`(@TempDir directory: File) {
        val images = CustomImageFiles(directory)

        assertFalse(images.exists(1L))
        images.write(1L, "cover".byteInputStream())
        assertTrue(images.exists(1L))
        assertEquals("cover", images.file(1L).readText())

        assertTrue(images.delete(1L))
        assertFalse(images.exists(1L))
        assertFalse(images.file(1L).exists())
    }

    @Test
    fun `images already on disk are found`(@TempDir directory: File) {
        CustomImageFiles(directory).write(7L, "cover".byteInputStream())

        assertTrue(CustomImageFiles(directory).exists(7L))
    }

    @Test
    fun `orphan cleanup keeps images of entries still in the database`(@TempDir directory: File) = runBlocking {
        val images = CustomImageFiles(directory)
        listOf(1L, 2L, 3L).forEach { images.write(it, "cover".byteInputStream()) }

        assertEquals(2, images.deleteOrphans { listOf(2L, 4L) })

        assertFalse(images.exists(1L))
        assertTrue(images.exists(2L))
        assertFalse(images.exists(3L))
        assertEquals(listOf(images.file(2L).name), directory.list()!!.toList())
    }

    @Test
    fun `image added while the ids load is not an orphan`(@TempDir directory: File) = runBlocking {
        val images = CustomImageFiles(directory)

        val deleted = images.deleteOrphans {
            images.write(5L, "cover".byteInputStream())
            emptyList()
        }

        assertEquals(0, deleted)
        assertTrue(images.exists(5L))
    }

    @Test
    fun `leftover partial files are not indexed`(@TempDir directory: File) {
        File(directory, "abc.tmp").writeText("half")

        val images = CustomImageFiles(directory)
        images.write(1L, "cover".byteInputStream())

        assertTrue(images.exists(1L))
        assertEquals(setOf("abc.tmp", images.file(1L).name), directory.list()!!.toSet())
    }
}
