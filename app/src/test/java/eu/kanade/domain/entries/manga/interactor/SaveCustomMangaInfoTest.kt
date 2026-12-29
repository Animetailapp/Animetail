package eu.kanade.domain.entries.manga.interactor

import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.manga.interactor.SetCustomMangaInfo
import tachiyomi.domain.entries.manga.model.CustomMangaInfo
import tachiyomi.domain.entries.manga.model.Manga

class SaveCustomMangaInfoTest {

    private val setCustomMangaInfo = mockk<SetCustomMangaInfo>(relaxed = true)
    private val downloadManager = mockk<MangaDownloadManager>(relaxed = true)
    private val saveCustomMangaInfo = SaveCustomMangaInfo(setCustomMangaInfo, mockk(relaxed = true), downloadManager)

    private val manga = Manga.create().copy(id = 1L, favoriteAt = 2L, ogTitle = "Source title")

    @Test
    fun `moves the downloads to the new title before showing it`() = runTest {
        val info = CustomMangaInfo(id = 1L, title = "New title")

        saveCustomMangaInfo.await(manga, info)

        coVerifyOrder {
            downloadManager.renameManga(manga, "New title")
            setCustomMangaInfo.set(info)
        }
    }

    @Test
    fun `moves the downloads back when the title is reset`() = runTest {
        saveCustomMangaInfo.await(manga, CustomMangaInfo(id = 1L, title = null))

        coVerify { downloadManager.renameManga(manga, "Source title") }
    }

    @Test
    fun `leaves the downloads of an entry outside the library, which keeps the source's title`() = runTest {
        saveCustomMangaInfo.await(manga.copy(favoriteAt = null), CustomMangaInfo(id = 1L, title = "New title"))

        coVerify(exactly = 0) { downloadManager.renameManga(any(), any()) }
    }
}
