package eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.SAnime
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.entries.anime.model.Anime
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AnimeSearchViewModelTest {

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `refreshing asks a failed source again`() = runBlocking<Unit> {
        val source = source()
        coEvery { source.getSearchAnime(any(), any(), any()) } throws IOException("Cloudflare")
        val viewModel = viewModel(source)
        viewModel.search()
        viewModel.awaitResult(source).shouldBeInstanceOf<AnimeSearchItemResult.Error>()

        coEvery { source.getSearchAnime(any(), any(), any()) } returns page()
        viewModel.refresh()

        viewModel.awaitResult(source).shouldBeInstanceOf<AnimeSearchItemResult.Success>()
    }

    @Test
    fun `a failed refresh keeps the results already shown`() = runBlocking<Unit> {
        val source = source()
        coEvery { source.getSearchAnime(any(), any(), any()) } returns page()
        val viewModel = viewModel(source)
        viewModel.search()
        val shown = viewModel.awaitResult(source)

        coEvery { source.getSearchAnime(any(), any(), any()) } throws IOException("offline")
        viewModel.refresh()

        viewModel.awaitResult(source) shouldBe shown
    }

    private suspend fun AnimeSearchViewModel.awaitResult(source: AnimeSource) = withTimeout(5_000) {
        state.first { !it.isRefreshing && it.total > 0 && it.progress == it.total }.items[source]
    }

    private fun source() = mockk<AnimeSource> {
        every { id } returns 1L
        every { name } returns "Source"
        every { lang } returns "en"
        every { getFilterList() } returns AnimeFilterList()
    }

    private fun page() = AnimesPage(
        listOf(
            SAnime.create().apply {
                url = "/gintama"
                title = "Gintama"
            },
        ),
        hasNextPage = false,
    )

    private fun viewModel(source: AnimeSource): AnimeSearchViewModel {
        val preferences = SourcePreferences(InMemoryPreferenceStore())
        return object : AnimeSearchViewModel(
            initialState = State(searchQuery = "gintama"),
            sourcePreferences = preferences,
            sourceManager = mockk(),
            extensionManager = mockk(),
            networkToLocalAnime = mockk { coEvery { await(any()) } returns Anime.create() },
            getAnime = mockk(),
            preferences = preferences,
        ) {
            override fun getEnabledSources() = listOf(source)
        }
    }
}
