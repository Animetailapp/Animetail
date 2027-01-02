package eu.kanade.domain.track.manga.interactor

import eu.kanade.domain.entries.manga.interactor.SaveCustomMangaInfo
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.tachiyomi.data.track.MangaTracker
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.manga.interactor.SetCustomMangaInfo
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.entries.manga.model.MangaUpdate
import tachiyomi.domain.track.manga.model.MangaTrack

class FillCustomMangaInfoFromTrackerTest {

    private val manga = Manga.create().copy(id = 1L, source = 2L, favoriteAt = 3L, coverLastModified = 4L)
    private val track = mockk<MangaTrack> { every { mangaId } returns manga.id }
    private val tracker = mockk<MangaTracker> {
        coEvery { getMangaMetadata(track) } returns TrackMangaMetadata(title = "Sousou no Frieren")
    }

    @Test
    fun `changes the manga so the open screens show the tracker info`() = runTest {
        val setCustomMangaInfo = mockk<SetCustomMangaInfo>(relaxed = true)
        val update = slot<MangaUpdate>()
        val updateManga = mockk<UpdateManga> { coEvery { await(capture(update)) } returns true }

        FillCustomMangaInfoFromTracker(
            trackPreferences = mockk { every { useTrackerInfo.get() } returns true },
            getManga = mockk { coEvery { await(manga.id) } returns manga },
            getCustomMangaInfo = mockk { every { get(manga.id) } returns null },
            saveCustomMangaInfo = SaveCustomMangaInfo(setCustomMangaInfo, updateManga, mockk(relaxed = true)),
        ).await(tracker, track)

        coVerify { setCustomMangaInfo.set(match { it.title == "Sousou no Frieren" }) }
        assertNotEquals(manga, manga.copy(coverLastModified = update.captured.coverLastModified!!))
    }
}
