package eu.kanade.tachiyomi.util.system

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile

class FileLogcatLoggerTest {

    @TempDir
    lateinit var dir: File

    private val current by lazy { File(dir, "app.log") }

    @Test
    fun `rotation keeps the newest files and drops the oldest`() {
        val rotations = FileLogcatLogger.ROTATED_FILES + 2
        repeat(rotations) { i ->
            current.writeText("file $i")
            FileLogcatLogger.rotate(current)
        }
        current.writeText("current")

        val files = FileLogcatLogger.logFiles(current)

        // Oldest first, as the log viewer and the shared crash log read them
        val kept = (rotations - FileLogcatLogger.ROTATED_FILES until rotations).map { "file $it" }
        assertEquals(kept + "current", files.map(File::readText))
        assertEquals(current, files.last())
    }

    @Test
    fun `log files before the first rotation are just the current one`() {
        current.writeText("current")

        assertEquals(listOf(current), FileLogcatLogger.logFiles(current))
    }

    @Test
    fun `a burst of messages rotates at the cap without waiting for the writer to be idle`() {
        val line = "x".repeat(99) + "\n"
        RotatingLogFile(current, maxBytes = 1000).use { logFile ->
            // Never flushed in between, as when the queue does not run empty
            repeat(25) { logFile.append(line) }
        }

        val files = FileLogcatLogger.logFiles(current)
        assertEquals(listOf(1100L, 1100L, 300L), files.map(File::length))
        assertEquals(line.repeat(25), files.joinToString("") { it.readText() })
    }

    @Test
    fun `a file emptied while open is not rotated early`() {
        val line = "x".repeat(99) + "\n"
        RotatingLogFile(current, maxBytes = 1000).use { logFile ->
            repeat(8) { logFile.append(line) }
            logFile.flush()
            RandomAccessFile(current, "rw").use { it.setLength(0) }
            repeat(3) { logFile.append(line) }
        }

        assertEquals(listOf(current), FileLogcatLogger.logFiles(current))
    }

    @Test
    fun `sharing copies everything when it fits`() {
        val files = writeLogFiles("a1\na2\n", "b1\n", "c1\nc2\n")

        assertEquals("a1\na2\nb1\nc1\nc2\n", copyNewest(files, maxBytes = 100))
    }

    @Test
    fun `sharing keeps the newest bytes and starts at a line boundary`() {
        val files = writeLogFiles("old line\n", "line one\nline two\n", "newest\n")

        // The newest file takes 7 bytes. 5 left cut into "line two", which is dropped as a whole
        assertEquals("newest\n", copyNewest(files, maxBytes = 12))
        // 9 left start exactly at "line two"
        assertEquals("line two\nnewest\n", copyNewest(files, maxBytes = 16))
        // 13 left cut into "line one"
        assertEquals("line two\nnewest\n", copyNewest(files, maxBytes = 20))
        // 19 left take the middle file whole and cut one byte into the oldest file's only line
        assertEquals("line one\nline two\nnewest\n", copyNewest(files, maxBytes = 26))
    }

    @Test
    fun `sharing skips a file rotated away after listing`() {
        val files = writeLogFiles("gone\n", "kept\n")
        files.first().delete()

        assertEquals("kept\n", copyNewest(files, maxBytes = 100))
    }

    private fun writeLogFiles(vararg contents: String): List<File> =
        contents.mapIndexed { i, text -> File(dir, "log$i").apply { writeText(text) } }

    private fun copyNewest(files: List<File>, maxBytes: Long): String {
        val out = ByteArrayOutputStream()
        FileLogcatLogger.copyNewest(files, maxBytes, out)
        return out.toString(Charsets.UTF_8)
    }
}
