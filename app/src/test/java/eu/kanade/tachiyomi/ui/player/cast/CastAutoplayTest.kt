package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.domain.items.episode.model.toDbEpisode
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.ui.player.PlayerPlaylist
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.unmockkConstructor
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore.InMemoryPreference
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

@OptIn(ExperimentalCoroutinesApi::class)
class CastAutoplayTest {

    private val episodeEnded = MutableSharedFlow<Long>()
    private val events = mutableListOf<String>()

    private val controller = mockk<DirectCastController> {
        every { episodeEnded } returns this@CastAutoplayTest.episodeEnded
    }

    private val player = object : CastAutoplay.AttachedPlayer {
        override var castingEpisodeId: Long? = 1L
        override var loadsVideos = true
        override var nextEpisodeId: Long? = 2L
        override fun onReceiverFinished(advance: Boolean) {
            events += "player advance=$advance"
        }
    }

    // Episodes are unknown here, so without a player nothing can be sent.
    private fun autoplay(enabled: Boolean = true) = CastAutoplay(
        context = mockk(),
        directController = controller,
        playlist = mockk(),
        getEpisode = mockk { coEvery { await(any()) } returns null },
        getAnime = mockk(),
        playerPreferences = mockk<PlayerPreferences> {
            every { autoplayEnabled() } returns InMemoryPreference("autoplay", enabled, false)
        },
        watchPartyManager = mockk(),
    ).apply {
        start()
        attach(player)
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(CastProgressSync)
        coEvery { CastProgressSync.finish(any(), any()) } answers { events += "saved ${secondArg<Long>()}" }
    }

    @AfterEach
    fun tearDown() {
        unmockkObject(CastProgressSync)
        unmockkConstructor(EpisodeCastSender::class)
        Dispatchers.resetMain()
    }

    @Test
    fun `the finished episode is saved as seen before the player moves on`() = runTest {
        autoplay()

        episodeEnded.emit(1)

        assertEquals(listOf("saved 1", "player advance=true"), events)
    }

    @Test
    fun `the player stays on the last episode`() = runTest {
        autoplay()
        player.nextEpisodeId = null

        episodeEnded.emit(1)

        assertEquals(listOf("saved 1", "player advance=false"), events)
    }

    @Test
    fun `the player stays on the episode with autoplay off`() = runTest {
        autoplay(enabled = false)

        episodeEnded.emit(1)

        assertEquals(listOf("saved 1", "player advance=false"), events)
    }

    @Test
    fun `the player is left alone when it shows another episode`() = runTest {
        autoplay()
        player.castingEpisodeId = 2

        episodeEnded.emit(1)

        assertEquals(listOf("saved 1"), events)
    }

    @Test
    fun `a closed player is left alone`() = runTest {
        autoplay().detach(player)

        episodeEnded.emit(1)

        assertEquals(listOf("saved 1"), events)
    }

    // A receiver numbers its media from 1 again in every session, and an episode can be cast twice.
    @Test
    fun `the same episode advances again in a later session`() = runTest {
        autoplay()

        episodeEnded.emit(1)
        episodeEnded.emit(1)

        assertEquals(List(2) { listOf("saved 1", "player advance=true") }.flatten(), events)
    }

    @Test
    fun `without a player the next episode is sent`() = runTest {
        sendWithoutPlayer(mayOpen = true)

        coVerify { anyConstructed<EpisodeCastSender>().send(any(), match { it.id == 2L }, any(), any(), any(), any()) }
    }

    @Test
    fun `a watch party where only the host chooses gets nothing sent`() = runTest {
        sendWithoutPlayer(mayOpen = false)

        coVerify(exactly = 0) {
            anyConstructed<EpisodeCastSender>().send(any(), any(), any(), any(), any(), any())
        }
    }

    // The cast controls open over the player, which loads nothing while it is behind them.
    @Test
    fun `a player behind another screen stays and its next episode is sent`() = runTest {
        player.loadsVideos = false
        player.nextEpisodeId = 3
        sendWithoutPlayer(mayOpen = true, attached = player)

        assertEquals(listOf("saved 1", "player advance=false"), events.take(2))
        coVerify { anyConstructed<EpisodeCastSender>().send(any(), match { it.id == 3L }, any(), any(), any(), any()) }
    }

    private suspend fun sendWithoutPlayer(mayOpen: Boolean, attached: CastAutoplay.AttachedPlayer? = null) {
        val anime = Anime.create().copy(id = 10)
        val episodes = listOf(1L, 2L, 3L).map { Episode.create().copy(id = it, animeId = anime.id) }
        mockkConstructor(EpisodeCastSender::class)
        coEvery { anyConstructed<EpisodeCastSender>().send(any(), any(), any(), any(), any(), any()) } returns true
        every { CastProgressSync.isStillEnded(any(), any()) } returns true
        CastAutoplay(
            context = mockk(),
            directController = controller,
            playlist = mockk<PlayerPlaylist> {
                coEvery { episodes(any(), any()) } returns
                    episodes.map { it.toDbEpisode() }
            },
            getEpisode = mockk { coEvery { await(any()) } answers { episodes.first { it.id == firstArg<Long>() } } },
            getAnime = mockk { coEvery { await(any()) } returns anime },
            playerPreferences = mockk<PlayerPreferences> {
                every { autoplayEnabled() } returns InMemoryPreference("autoplay", true, false)
            },
            watchPartyManager = mockk<WatchPartyManager> { coEvery { mayOpen(any(), any()) } returns mayOpen },
        ).apply {
            start()
            attached?.let(::attach)
        }
        // Another end is only saved once what the first one started is done.
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                while (events.count { it == "saved 1" } < 2) {
                    episodeEnded.emit(1)
                    delay(10)
                }
            }
        }
    }
}
