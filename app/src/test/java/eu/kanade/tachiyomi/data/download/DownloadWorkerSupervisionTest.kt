package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.data.download.manga.DownloadWorkerSupervision
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadWorkerSupervisionTest {

    private val supervision = DownloadWorkerSupervision()
    private var downloaderRunning = false

    @Test
    fun `a start while the worker is shutting down keeps the worker supervising`() {
        val lease = supervision.attach()
        // The worker's loop has seen the downloader stop and is about to let go.
        downloaderRunning = false

        assertTrue(supervision.startSupervised { downloaderRunning = true })
        assertFalse(supervision.detachIfIdle(lease) { downloaderRunning })
    }

    @Test
    fun `a start after the worker let go asks for a new worker`() {
        val lease = supervision.attach()
        assertTrue(supervision.detachIfIdle(lease) { downloaderRunning })

        assertFalse(supervision.startSupervised { downloaderRunning = true })
        assertFalse(downloaderRunning)
    }

    @Test
    fun `a finishing worker cannot release the worker that replaced it`() {
        val previous = supervision.attach()
        assertTrue(supervision.detachIfIdle(previous) { downloaderRunning })
        val next = supervision.attach()

        // The previous worker only now reaches its cleanup.
        assertFalse(supervision.detach(previous))
        assertTrue(supervision.startSupervised { downloaderRunning = true })
        assertFalse(supervision.detachIfIdle(next) { downloaderRunning })
    }

    @Test
    fun `a canceled worker still supervising may stop the downloader and stops taking starts`() {
        val lease = supervision.attach()

        assertTrue(supervision.detach(lease))
        assertFalse(supervision.startSupervised { downloaderRunning = true })
    }

    @Test
    fun `without a worker the start is left to the caller`() {
        assertFalse(supervision.startSupervised { downloaderRunning = true })
        assertFalse(downloaderRunning)
    }
}
