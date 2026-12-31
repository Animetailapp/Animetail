package eu.kanade.tachiyomi.data.watchparty.episode

import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.anime.LibraryAnime

class PartyLibraryTest {
    private val open = anime(1, "Open")
    private val secret = anime(2, "Secret")
    private val seasonOfSecret = anime(3, "Season", parentId = 2)
    private val entries = listOf(open, secret, seasonOfSecret)
    private var isIncognito = false

    private val library = PartyLibrary(
        getHistory = mockk<GetAnimeHistory> {
            every { subscribe(any()) } returns flowOf(
                entries.map { anime ->
                    mockk<AnimeHistoryWithRelations>(relaxed = true) { every { animeId } returns anime.id }
                },
            )
        },
        getLibrary = mockk<GetLibraryAnime> {
            every { subscribe() } returns
                flowOf(entries.map { LibraryAnime(it, 0, 0, 0, 0, 0, 0, 0, 0) })
        },
        getCategories = mockk {
            every { subscribe() } returns flowOf(
                listOf(
                    Category(0, "", 0, 0, hidden = false),
                    Category(5, "Hidden from others", 0, 0, hidden = false, secret = true),
                ),
            )
        },
        getNextEpisodes = mockk { coEvery { await(any(), any(), any()) } returns emptyList() },
        getAnime = mockk<GetAnime> { coEvery { await(any()) } answers { entries.find { it.id == firstArg<Long>() } } },
        getEpisodes = mockk { coEvery { await(any()) } returns emptyList() },
        getSeasons = mockk(),
        getIncognitoState = mockk<GetAnimeIncognitoState> { coEvery { await(any()) } answers { isIncognito } },
        updateFromRemote = mockk(),
        downloads = mockk { every { getDownloadCount(any<Anime>()) } returns 0 },
        sourceManager = mockk { every { getOrStub(any()).name } returns "Source" },
        database = mockk<AnimeDatabaseHandler> { every { subscribeToList<Long>(any()) } returns flowOf(listOf(2L)) },
    )

    @Test
    fun `secret entries and their seasons aren't offered`() = runTest {
        assertEquals(listOf("Open"), library.recent().first().map(PartyAnime::title))
        assertEquals(listOf("Open"), library.shelf().first().entries.map { it.anime.title })
    }

    @Test
    fun `secret categories aren't among the filters`() = runTest {
        assertEquals(listOf(0L), library.shelf().first().categories.map(Category::id))
    }

    @Test
    fun `the others aren't told a private anime`() = runTest {
        assertEquals("Open", library.plan(1)?.first?.title)
        assertNull(library.plan(2))
        assertNull(library.plan(3))
        isIncognito = true
        assertNull(library.plan(1))
    }

    @Test
    fun `it's known when an anime of the room becomes secret, also by its series`() = runTest {
        assertEquals(listOf(false, true, true), listOf(1L, 2L, 3L).map { library.isSecret(it).first() })
    }

    @Test
    fun `episodes go from the first to the last`() {
        val numbered = listOf(episode(3.0, order = 0), episode(1.0, order = 2), episode(2.0, order = 1))
        assertEquals(listOf(1.0, 2.0, 3.0), numbered.fromFirstToLast().map(Episode::episodeNumber))
        val unnumbered = listOf(episode(-1.0, order = 0), episode(-1.0, order = 1))
        assertEquals(listOf(1L, 0L), unnumbered.fromFirstToLast().map(Episode::sourceOrder))
    }

    private fun anime(id: Long, title: String, parentId: Long? = null) =
        Anime.create().copy(id = id, ogTitle = title, parentId = parentId)

    private fun episode(number: Double, order: Long) =
        Episode.create().copy(episodeNumber = number, sourceOrder = order)
}
