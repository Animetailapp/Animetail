package eu.kanade.tachiyomi.data.watchparty.episode

import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetAnimeFavorites
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager

class PartyEpisodeFinderTest {
    private val saved = anime(1, "Hero Story Saved")
    private val secret = anime(2, "Hero Story Secret")
    private val seasonOfSecret = anime(3, "Hero Story Season", parentId = 2)
    private val watched = anime(4, "Hero Story Watched")
    private val unrelated = anime(5, "Cooking")
    private val entries = listOf(saved, secret, seasonOfSecret, watched, unrelated)

    private val source = mockk<AnimeCatalogueSource> {
        every { id } returns 7
        every { lang } returns "es"
        every { name } returns "Source"
        every { getFilterList() } returns AnimeFilterList()
        coEvery { getSearchAnime(any(), any(), any()) } returns AnimesPage(
            entries.map { entry ->
                SAnime.create().apply {
                    url = "/${entry.id}"
                    title = entry.title
                }
            },
            false,
        )
    }

    private val finder = PartyEpisodeFinder(
        getAnime = mockk<GetAnime> { coEvery { await(any()) } answers { entries.find { it.id == firstArg<Long>() } } },
        getFavorites = mockk<GetAnimeFavorites> { coEvery { await() } returns listOf(saved, secret, unrelated) },
        getSeasons = mockk(),
        getEpisodes = mockk { coEvery { await(any()) } returns listOf(episode(13), episode(14), episode(2)) },
        networkToLocalAnime = mockk<NetworkToLocalAnime> {
            coEvery { await(any()) } answers { entries.first { it.title == firstArg<Anime>().title } }
        },
        updateFromRemote = mockk(relaxed = true),
        sourceManager = mockk<AnimeSourceManager> {
            every { getVisibleCatalogueSources() } returns listOf(source)
            every { this@mockk.get(any<Long>()) } returns source
            every { getOrStub(any()).name } returns "Source"
            every { isInitialized } returns MutableStateFlow(true)
        },
        sourcePreferences = mockk {
            every { pinnedAnimeSources.get() } returns emptySet()
            every { enabledLanguages.get() } returns setOf("es")
            every { disabledAnimeSources.get() } returns emptySet()
        },
        database = mockk<AnimeDatabaseHandler> { every { subscribeToList<Long>(any()) } returns flowOf(listOf(2L)) },
        episodeDownload = mockk { coEvery { isInDevice(any(), any()) } returns false },
        library = mockk { every { recent() } returns flowOf(listOf(PartyAnime(4, watched.title, "Source", mockk()))) },
    )

    @Test
    fun `what looks like it comes from the library, the history and the sources`() = runTest {
        assertEquals(setOf(1L, 4L), finder.suggest("Hero Story", null).map(PartyAnime::animeId).toSet())
    }

    @Test
    fun `secret entries and their seasons aren't found`() = runTest {
        assertEquals(
            setOf(1L, 4L, 5L),
            finder.searchEverywhere("Hero").last().results.single().animes.map(PartyAnime::animeId).toSet(),
        )
    }

    @Test
    fun `what the user chose is found, and the next one from there`() = runTest {
        val choice = finder.choiceOf(animeId = 1, episodeId = 13, content = watching(1.0))

        assertEquals(13L, (finder.find(watching(1.0), choice) as PartyEpisode.Found).episodeId)
        assertEquals(14L, (finder.find(watching(2.0), choice) as PartyEpisode.Found).episodeId)
    }

    @Test
    fun `an episode that the chosen source doesn't have isn't replaced by the one with its number`() = runTest {
        val choice = OwnChoice(animeId = 1, episodeShift = 20.0)

        assertEquals(PartyEpisode.MissingEpisode::class, finder.find(watching(2.0), choice)::class)
    }

    @Test
    fun `an entry named like the series isn't taken for one of its seasons`() = runTest {
        val season = watching(13.0).copy(title = "Second season", seriesTitle = saved.title)
        assertEquals(PartyEpisode.NotFound::class, finder.find(season, choice = null)::class)
        val same = season.copy(title = saved.title)
        assertEquals(13L, (finder.find(same, choice = null) as PartyEpisode.Found).episodeId)
    }

    @Test
    fun `a source that runs out of its own time doesn't stop the others`() = runTest {
        coEvery { source.getSearchAnime(any(), any(), any()) } coAnswers { withTimeout(1) { awaitCancellation() } }
        assertEquals(0, finder.searchEverywhere("Hero").last().pending)
    }

    private fun watching(number: Double) = WatchedContent(saved.title, number, "", "Source")

    private fun episode(number: Long) =
        Episode.create().copy(id = number, animeId = 1, episodeNumber = number.toDouble(), name = "Episode $number")

    private fun anime(id: Long, title: String, parentId: Long? = null) =
        Anime.create().copy(id = id, ogTitle = title, parentId = parentId)
}
