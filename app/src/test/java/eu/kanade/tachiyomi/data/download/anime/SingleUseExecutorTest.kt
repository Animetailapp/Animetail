package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.ExecutorService

/**
 * ffprobe keeps its `-o` output file in a thread-local variable that is never reset, so a run on a
 * thread that ran one before fails. Each run must get a thread nothing ran on before.
 */
class SingleUseExecutorTest {

    private val outputFile = ThreadLocal<String>()

    private fun ExecutorService.probe(file: String): Pair<Thread, String?> = submit<Pair<Thread, String?>> {
        val previous = outputFile.get()
        outputFile.set(file)
        Thread.currentThread() to previous
    }.get()

    @Test
    fun `each call runs on a thread that has no state from earlier calls`() = runTest {
        val (firstThread, firstPrevious) = withSingleUseExecutor { it.probe("first.txt") }
        val (secondThread, secondPrevious) = withSingleUseExecutor { it.probe("second.txt") }

        assertNull(firstPrevious)
        assertNull(secondPrevious)
        assertNotSame(firstThread, secondThread)
    }

    @Test
    fun `the thread ends after the call`() = runTest {
        lateinit var executor: ExecutorService
        val result = withSingleUseExecutor {
            executor = it
            it.probe("file.txt")
            "done"
        }

        assertEquals("done", result)
        assertTrue(executor.isShutdown)
    }
}
