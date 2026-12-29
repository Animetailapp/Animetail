package eu.kanade.tachiyomi.ui.reader.viewer

import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.source.MangaSource
import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.manga.model.Manga

class TransitionDownloadStateTest {

    private val manga = mockk<Manga> {
        every { title } returns "Title from the tracker"
        every { ogTitle } returns "Title from the source"
        every { source } returns 1L
    }
    private val source = mockk<MangaSource>()
    private val transition = mockk<ChapterTransition> {
        every { from.pageLoader } returns null
        every { to } returns mockk {
            every { chapter } returns mockk(relaxed = true)
        }
    }

    @Test
    fun `finds a downloaded chapter of a renamed manga in the index`() {
        val downloadManager = mockk<MangaDownloadManager> {
            every { isChapterDownloaded(any(), any(), any(), any(), any()) } answers { arg<String>(3) == manga.title }
        }

        assertTrue(downloadManager.transitionDownloadState(transition, manga, source)!!.goingToChapterDownloaded)
    }

    @Test
    fun `finds a downloaded chapter of a renamed manga on disk`() = runTest {
        val downloadManager = mockk<MangaDownloadManager> {
            every { isChapterDownloaded(any(), any(), any(), any(), any()) } returns false
            every { isChapterDownloadedOnDisk(any(), any(), any(), any(), any()) } answers {
                arg<String>(3) == manga.title
            }
        }
        val state = downloadManager.transitionDownloadState(transition, manga, source)!!

        state.checkDisk()

        assertTrue(state.goingToChapterDownloaded)
    }
}
