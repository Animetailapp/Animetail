package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.data.download.manga.MangaDownloadJob.Companion.startOrAdopt
import eu.kanade.tachiyomi.data.download.manga.MangaDownloader
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MangaDownloadJobTest {

    @Test
    fun `worker keeps managing a downloader started before it reached start`() {
        val downloader = mockk<MangaDownloader>()
        every { downloader.start() } returns false
        every { downloader.isRunning } returns true

        assertTrue(downloader.startOrAdopt())
    }

    @Test
    fun `worker starts an idle downloader`() {
        val downloader = mockk<MangaDownloader>()
        every { downloader.start() } returns true

        assertTrue(downloader.startOrAdopt())
    }

    @Test
    fun `worker fails when there is nothing to download`() {
        val downloader = mockk<MangaDownloader>()
        every { downloader.start() } returns false
        every { downloader.isRunning } returns false

        assertFalse(downloader.startOrAdopt())
    }
}
