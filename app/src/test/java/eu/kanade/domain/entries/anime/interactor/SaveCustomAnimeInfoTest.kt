package eu.kanade.domain.entries.anime.interactor

import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.interactor.SetCustomAnimeInfo
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.anime.model.CustomAnimeInfo

class SaveCustomAnimeInfoTest {

    private val setCustomAnimeInfo = mockk<SetCustomAnimeInfo>(relaxed = true)
    private val downloadManager = mockk<AnimeDownloadManager>(relaxed = true)
    private val saveCustomAnimeInfo = SaveCustomAnimeInfo(setCustomAnimeInfo, mockk(relaxed = true), downloadManager)

    private val anime = Anime.create().copy(id = 1L, favorite = true, ogTitle = "Source title")

    @Test
    fun `moves the downloads to the new title before showing it`() = runTest {
        val info = CustomAnimeInfo(id = 1L, title = "New title")

        saveCustomAnimeInfo.await(anime, info)

        coVerifyOrder {
            downloadManager.renameAnime(anime, "New title")
            setCustomAnimeInfo.set(info)
        }
    }

    @Test
    fun `moves the downloads back when the title is reset`() = runTest {
        saveCustomAnimeInfo.await(anime, CustomAnimeInfo(id = 1L, title = null))

        coVerify { downloadManager.renameAnime(anime, "Source title") }
    }

    @Test
    fun `leaves the downloads of an entry outside the library, which keeps the source's title`() = runTest {
        saveCustomAnimeInfo.await(anime.copy(favorite = false), CustomAnimeInfo(id = 1L, title = "New title"))

        coVerify(exactly = 0) { downloadManager.renameAnime(any(), any()) }
    }
}
