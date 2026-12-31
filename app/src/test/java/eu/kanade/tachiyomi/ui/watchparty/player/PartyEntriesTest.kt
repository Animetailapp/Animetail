package eu.kanade.tachiyomi.ui.watchparty.player

import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisodeDownload
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager

class PartyEntriesTest {
    private val visible = Category(id = 1, name = "Watching", order = 0, flags = 0, hidden = false)
    private val secret = Category(id = 2, name = "Secret", order = 1, flags = 0, hidden = false, secret = true)
    private val series = Anime.create().copy(id = 10, ogTitle = "Series")
    private val season = Anime.create().copy(id = 11, ogTitle = "Season 2", parentId = series.id)

    private val categories = MutableStateFlow(emptyMap<Long, List<Category>>())
    private val isIncognito = MutableStateFlow(false)
    private val entries = PartyEntries(
        getAnime = mockk<GetAnime> { coEvery { await(series.id) } returns series },
        getCategories = mockk<GetAnimeCategories> {
            every { subscribe(any<Long>()) } answers {
                val id = firstArg<Long>()
                categories.map { it[id].orEmpty() }
            }
        },
        getIncognitoState = mockk<GetAnimeIncognitoState> { every { subscribe(any()) } returns isIncognito },
        sourceManager = mockk<AnimeSourceManager> { every { getOrStub(any()).name } returns "Source" },
        episodeDownload = mockk<PartyEpisodeDownload> { coEvery { isInDevice(any(), any()) } returns false },
    )

    private suspend fun isPrivate(anime: Anime) =
        entries.entryOf(anime, Episode.create().copy(id = 1, animeId = anime.id), null).isPrivate

    @Test
    fun `an entry in visible categories is told to the room`() = runTest {
        categories.value = mapOf(series.id to listOf(visible))
        assertFalse(isPrivate(series))
        assertFalse(isPrivate(season))
    }

    @Test
    fun `an entry in a secret category is private although it's also in a visible one`() = runTest {
        categories.value = mapOf(series.id to listOf(visible, secret))
        assertTrue(isPrivate(series))
    }

    @Test
    fun `a season is as private as its series`() = runTest {
        categories.value = mapOf(series.id to listOf(secret))
        assertTrue(isPrivate(season))
    }

    @Test
    fun `anything is private in incognito`() = runTest {
        isIncognito.value = true
        assertTrue(isPrivate(series))
    }

    @Test
    fun `what is hidden while it plays becomes private`() = runTest(UnconfinedTestDispatcher()) {
        val told = mutableListOf<Boolean>()
        backgroundScope.launch { entries.isPrivate(season).toList(told) }
        categories.value = mapOf(series.id to listOf(secret))
        categories.value = emptyMap()
        isIncognito.value = true
        assertEquals(listOf(false, true, false, true), told)
    }
}
