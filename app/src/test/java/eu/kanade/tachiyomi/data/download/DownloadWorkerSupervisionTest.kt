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
        supervision.attach()
        // The worker's loop has seen the downloader stop and is about to let go.
        downloaderRunning = false

        assertTrue(supervision.startSupervised { downloaderRunning = true })
        assertFalse(supervision.detachIfIdle { downloaderRunning })
    }

    @Test
    fun `a start after the worker let go asks for a new worker`() {
        supervision.attach()
        assertTrue(supervision.detachIfIdle { downloaderRunning })

        assertFalse(supervision.startSupervised { downloaderRunning = true })
        assertFalse(downloaderRunning)
    }

    @Test
    fun `without a worker the start is left to the caller`() {
        assertFalse(supervision.startSupervised { downloaderRunning = true })
        assertFalse(downloaderRunning)
    }

    @Test
    fun `a canceled worker stops taking starts`() {
        supervision.attach()
        supervision.detach()

        assertFalse(supervision.startSupervised { downloaderRunning = true })
    }
}
