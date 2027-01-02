package eu.kanade.tachiyomi.data.fallback

import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.download.anime.LinkTimeoutException
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.entries.anime.fallback.model.AnimeFallbackMatch
import tachiyomi.domain.entries.anime.fallback.repository.AnimeFallbackRepository
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager

/**
 * [CrossSourceFallback.find] against fake extensions: the title search, the match cache, the
 * confirmation, multi-season entries and the episode number, as the player and downloader use it.
 */
class CrossSourceFallbackTest {

    private class FakeRepository : AnimeFallbackRepository {
        val sourceIds = mutableMapOf<Long, List<Long>>()
        val matches = mutableMapOf<Pair<Long, Long>, AnimeFallbackMatch>()

        override suspend fun getSourceIds(animeId: Long) = sourceIds[animeId]
        override suspend fun getSourceIdsByAnimeIds(animeIds: List<Long>) = sourceIds.filterKeys { it in animeIds }
        override suspend fun setSourceIds(animeId: Long, sourceIds: List<Long>?) {
            if (sourceIds == null) this.sourceIds.remove(animeId) else this.sourceIds[animeId] = sourceIds
        }
        override suspend fun getMatches(animeId: Long) = matches.values.filter { it.animeId == animeId }
        override suspend fun getMatch(animeId: Long, sourceId: Long) = matches[animeId to sourceId]
        override suspend fun setMatch(match: AnimeFallbackMatch) {
            matches[match.animeId to match.sourceId] = match
        }
        override suspend fun deleteMatch(animeId: Long, sourceId: Long) {
            matches.remove(animeId to sourceId)
        }
        override suspend fun deleteMatches(animeId: Long) {
            matches.keys.removeAll { it.first == animeId }
        }
    }

    @BeforeEach
    fun mockEpisodeLoader() {
        mockkObject(EpisodeLoader)
    }

    @AfterEach
    fun unmockEpisodeLoader() {
        unmockkObject(EpisodeLoader)
    }

    private val repository = FakeRepository()
    private val sources = mutableMapOf<Long, AnimeHttpSource>()
    private val sourceManager = mockk<AnimeSourceManager>().also { manager ->
        every { manager.get(any<Long>()) } answers { sources[firstArg<Long>()] }
        every { manager.getCatalogueSources() } answers { sources.values.toList() }
    }
    private val fallback = CrossSourceFallback(
        context = mockk(),
        sourceManager = sourceManager,
        repository = repository,
        playerPreferences = PlayerPreferences(InMemoryPreferenceStore()),
        getAnime = mockk<GetAnime> { coEvery { await(any<Long>()) } returns null },
    )

    private val anime = Anime.create().copy(id = 1, source = OWN_SOURCE, ogTitle = "Sousou no Frieren")

    private fun episode(number: Double) = Episode.create().copy(
        animeId = 1,
        name = "Episode $number",
        episodeNumber = number,
    )

    private fun entry(
        title: String,
        url: String = "/$title",
        fetchType: FetchType = FetchType.Episodes,
        season: Double = -1.0,
    ) = SAnime.create().also {
        it.title = title
        it.url = url
        it.fetch_type = fetchType
        it.season_number = season
    }

    private fun sEpisode(number: Int, url: String = "/ep$number") = SEpisode.create().also {
        it.name = "Episode $number"
        it.url = url
        it.episode_number = number.toFloat()
    }

    /**
     * A fake extension [id] named [name] whose search returns [results] and whose entries list
     * [episodesByUrl]; each episode has one hoster named after its url.
     */
    private fun source(
        id: Long,
        name: String,
        results: List<SAnime>,
        episodesByUrl: Map<String, List<SEpisode>> = emptyMap(),
        seasonsByUrl: Map<String, List<SAnime>> = emptyMap(),
    ): AnimeHttpSource {
        val source = mockk<AnimeHttpSource>(relaxed = true) {
            every { this@mockk.id } returns id
            every { this@mockk.name } returns name
            every { lang } returns "en"
            coEvery { getSearchAnime(any(), any(), any()) } returns AnimesPage(results, false)
            coEvery { getAnimeDetails(any()) } answers {
                val requested = firstArg<SAnime>()
                results.first { it.url == requested.url }
            }
            coEvery { getSeasonList(any()) } answers { seasonsByUrl[firstArg<SAnime>().url].orEmpty() }
            coEvery { getEpisodeList(any()) } answers { episodesByUrl[firstArg<SAnime>().url].orEmpty() }
        }
        coEvery { EpisodeLoader.getHosters(any(), any<SEpisode>(), source, any()) } answers {
            val episode = secondArg<SEpisode>()
            listOf(
                Hoster(
                    hosterUrl = episode.url,
                    hosterName = "$name ${episode.url}",
                    videoList = listOf(Video(episode.url, "1080p", episode.url)),
                ),
            )
        }
        sources[id] = source
        return source
    }

    @Test
    fun `a confident match is found by episode number and searched only once`() = runBlocking {
        val sourceA = source(
            SOURCE_A,
            "Source A",
            results = listOf(entry("Sousou no Frieren", "/frieren"), entry("Frieren Mini Anime", "/mini")),
            episodesByUrl = mapOf("/frieren" to (1..28).map { sEpisode(it, "/frieren/$it") }),
        )
        repository.setSourceIds(anime.id, listOf(SOURCE_A))

        val found = fallback.find(anime, episode(12.0), setOf(OWN_SOURCE), ask = null)!!

        assertEquals(SOURCE_A, found.source.id)
        assertEquals(listOf("/frieren/12"), found.episodes.map { it.url })
        assertEquals(listOf("/frieren/12"), found.hosters.map { it.hosterUrl })
        assertEquals("/frieren", repository.matches[anime.id to SOURCE_A]?.url)

        // The next episode reuses the remembered entry
        fallback.find(anime, episode(13.0), setOf(OWN_SOURCE), ask = null)!!
        coVerify(exactly = 1) { sourceA.getSearchAnime(any(), any(), any()) }
    }

    @Test
    fun `an uncertain match is skipped by the downloader and asked in the player`() = runBlocking {
        source(
            SOURCE_B,
            "Source B",
            results = listOf(
                entry("Frieren: Beyond Journey's End", "/kaa-frieren"),
                entry("Frieren (Dub)", "/kaa-dub"),
            ),
            episodesByUrl = mapOf("/kaa-frieren" to listOf(sEpisode(3, "/kaa/3"))),
        )
        repository.setSourceIds(anime.id, listOf(SOURCE_B))

        val skipped = mutableListOf<CrossSourceFallback.Skip>()
        assertNull(fallback.find(anime, episode(3.0), setOf(OWN_SOURCE), ask = null) { _, skip -> skipped += skip })
        assertEquals(listOf<CrossSourceFallback.Skip>(CrossSourceFallback.Skip.NeedsConfirmation), skipped)
        assertNull(repository.matches[anime.id to SOURCE_B])

        var asked: CrossSourceFallback.MatchQuestion? = null
        val found = fallback.find(anime, episode(3.0), setOf(OWN_SOURCE), ask = { question ->
            asked = question
            CrossSourceFallback.MatchAnswer.Picked(question.candidates.first { it.url == "/kaa-frieren" })
        })!!

        assertEquals("Sousou no Frieren", asked?.animeTitle)
        assertEquals(listOf("/kaa/3"), found.episodes.map { it.url })
        assertEquals(true, repository.matches[anime.id to SOURCE_B]?.confirmed)

        // Confirmed once: the downloader can use it now
        fallback.find(anime, episode(3.0), setOf(OWN_SOURCE), ask = null)!!
    }

    @Test
    fun `a source the user said lacks the show is not asked again`() = runBlocking {
        source(SOURCE_B, "Source B", results = listOf(entry("Frieren Recap"), entry("Frieren Recap 2")))
        repository.setSourceIds(anime.id, listOf(SOURCE_B))

        var questions = 0
        val notThere: suspend (CrossSourceFallback.MatchQuestion) -> CrossSourceFallback.MatchAnswer = {
            questions++
            CrossSourceFallback.MatchAnswer.NotOnSource
        }
        assertNull(fallback.find(anime, episode(1.0), setOf(OWN_SOURCE), notThere))
        assertNull(fallback.find(anime, episode(2.0), setOf(OWN_SOURCE), notThere))
        assertEquals(1, questions)
    }

    @Test
    fun `sources are tried in order, skipping ones without the episode or already tried`() = runBlocking {
        // Source A numbers the show absolutely (no episode 2): passed over, not mapped by position
        source(
            SOURCE_A,
            "Source A",
            results = listOf(entry("Sousou no Frieren", "/m")),
            episodesByUrl = mapOf("/m" to (101..128).map { sEpisode(it, "/m/$it") }),
        )
        source(
            SOURCE_C,
            "Source C",
            results = listOf(entry("Sousou no Frieren", "/p")),
            episodesByUrl = mapOf("/p" to (1..28).map { sEpisode(it, "/p/$it") }),
        )
        source(
            SOURCE_B,
            "Source B",
            results = listOf(entry("Sousou no Frieren", "/k")),
            episodesByUrl = mapOf("/k" to (1..28).map { sEpisode(it, "/k/$it") }),
        )
        repository.setSourceIds(anime.id, listOf(SOURCE_A, SOURCE_B, SOURCE_C))

        val skipped = mutableListOf<Pair<String, CrossSourceFallback.Skip>>()
        val found = fallback.find(anime, episode(2.0), setOf(OWN_SOURCE), ask = null) { source, skip ->
            skipped += source.name to skip
        }
        assertEquals("Source B", found?.source?.name)
        assertEquals(
            listOf<Pair<String, CrossSourceFallback.Skip>>("Source A" to CrossSourceFallback.Skip.NoEpisode(2.0)),
            skipped,
        )

        // Source B's videos failed too: the next one
        val next = fallback.find(anime, episode(2.0), setOf(OWN_SOURCE, SOURCE_B), ask = null)
        assertEquals("Source C", next?.source?.name)
        assertEquals(listOf("/p/2"), next?.episodes?.map { it.url })
    }

    @Test
    fun `a source that never answers is passed over`() = runTest {
        // Both matched before: the search runs outside the test's virtual time
        val stuck = source(SOURCE_A, "Source A", results = listOf(entry("Sousou no Frieren", "/m")))
        coEvery { stuck.getEpisodeList(any()) } coAnswers { awaitCancellation() }
        source(
            SOURCE_B,
            "Source B",
            results = listOf(entry("Sousou no Frieren", "/k")),
            episodesByUrl = mapOf("/k" to listOf(sEpisode(2, "/k/2"))),
        )
        repository.setMatch(AnimeFallbackMatch(anime.id, SOURCE_A, "/m", "Sousou no Frieren", true, 0))
        repository.setMatch(AnimeFallbackMatch(anime.id, SOURCE_B, "/k", "Sousou no Frieren", true, 0))
        repository.setSourceIds(anime.id, listOf(SOURCE_A, SOURCE_B))

        val skipped = mutableListOf<CrossSourceFallback.Skip>()
        val found = fallback.find(anime, episode(2.0), setOf(OWN_SOURCE), ask = null) { _, skip -> skipped += skip }

        assertEquals("Source B", found?.source?.name)
        val error = (skipped.single() as CrossSourceFallback.Skip.Failed).error
        assertTrue(error is LinkTimeoutException)
    }

    @Test
    fun `a multi-season entry gives the season with the anime's number`() = runBlocking {
        val season2 = Anime.create().copy(id = 2, source = OWN_SOURCE, ogTitle = "Oshi no Ko Season 2")
        source(
            SOURCE_A,
            "Source A",
            results = listOf(entry("Oshi no Ko Season 2", "/onk", fetchType = FetchType.Seasons)),
            seasonsByUrl = mapOf(
                "/onk" to listOf(entry("Season 1", "/onk/1", season = 1.0), entry("Season 2", "/onk/2", season = 2.0)),
            ),
            episodesByUrl = mapOf(
                "/onk/1" to (1..11).map { sEpisode(it, "/onk/1/$it") },
                "/onk/2" to (1..13).map { sEpisode(it, "/onk/2/$it") },
            ),
        )
        repository.setSourceIds(season2.id, listOf(SOURCE_A))

        val found = fallback.find(season2, episode(5.0).copy(animeId = 2), setOf(OWN_SOURCE), ask = null)
        assertEquals(listOf("/onk/2/5"), found?.episodes?.map { it.url })
    }

    @Test
    fun `the default list needs the switch on, the show list wins, and its own source is left out`() = runBlocking {
        // InMemoryPreferenceStore forgets values set through a preference it handed out
        val enabled = InMemoryPreferenceStore.InMemoryPreference("enabled", null, false)
        val defaultList = InMemoryPreferenceStore.InMemoryPreference<List<Long>>("sources", null, emptyList())
        val preferences = mockk<PlayerPreferences> {
            every { crossSourceFallback() } returns enabled
            every { crossSourceFallbackSources() } returns defaultList
        }
        val fallback = CrossSourceFallback(mockk(), sourceManager, repository, preferences, mockk())
        source(OWN_SOURCE, "Own", results = emptyList())
        source(SOURCE_A, "Source A", results = emptyList())
        source(SOURCE_B, "Source B", results = emptyList())

        defaultList.set(listOf(OWN_SOURCE, SOURCE_B, SOURCE_A))
        assertEquals(emptyList<Long>(), fallback.sourcesFor(anime).map { it.id })

        enabled.set(true)
        assertEquals(listOf(SOURCE_B, SOURCE_A), fallback.sourcesFor(anime).map { it.id })

        // The show's own list wins; an empty one turns the fallback off for it
        repository.setSourceIds(anime.id, emptyList())
        assertEquals(emptyList<Long>(), fallback.sourcesFor(anime).map { it.id })
    }

    private companion object {
        const val OWN_SOURCE = 100L
        const val SOURCE_A = 1L
        const val SOURCE_B = 2L
        const val SOURCE_C = 3L
    }
}
