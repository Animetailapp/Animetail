package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class FreshLinkLoaderTest {

    private val hosterList = MutableStateFlow<List<Hoster>>(emptyList())
    private val hosterState = MutableStateFlow<List<HosterState>>(emptyList())
    private val loader = FreshLinkLoader(hosterList, HosterStateWriter(hosterList, hosterState)) { currentEpisodeId }
    private var currentEpisodeId = 1L
    private val requestedHosters = mutableListOf<Hoster>()

    private fun show(hosters: List<Hoster>) {
        hosterList.value = hosters
        hosterState.value = hosters.map { HosterState.Idle(it.hosterName) }
    }

    private suspend fun reload(hosters: List<Hoster>, onRefetch: () -> Unit = {}) = loader.reload(
        episodeId = 1L,
        hosters = hosters,
        index = 0,
        refetch = { hoster ->
            onRefetch()
            hoster.also(requestedHosters::add)
        },
        extract = { hoster ->
            requestedHosters += hoster
            HosterState.Error(hoster.hosterName)
        },
    )

    @Test
    fun `a reload that waited while the episode changed leaves the new episode alone`() = runTest {
        val episodeA = listOf(Hoster(hosterUrl = "https://voe.sx/e/1", hosterName = "Voe"))
        val episodeB = listOf(Hoster(hosterUrl = "https://voe.sx/e/2", hosterName = "Voe"))
        show(episodeA)
        val videoSelection = Mutex(locked = true)
        val reload = async { videoSelection.withLock { reload(episodeA) } }
        runCurrent()

        show(episodeB)
        videoSelection.unlock()

        assertNull(reload.await())
        assertEquals(emptyList<Hoster>(), requestedHosters)
        assertSame(episodeB, hosterList.value)
        assertEquals(listOf(HosterState.Idle("Voe")), hosterState.value)
    }

    @Test
    fun `a reload stops when the episode changed but its hosters haven't arrived yet`() = runTest {
        val episodeA = listOf(Hoster(hosterName = "Voe", videoList = emptyList()))
        show(episodeA)
        val videoSelection = Mutex(locked = true)
        val reload = async { videoSelection.withLock { reload(episodeA) } }
        runCurrent()

        currentEpisodeId = 2L
        videoSelection.unlock()

        assertNull(reload.await())
        assertEquals(emptyList<Hoster>(), requestedHosters)
        assertEquals(listOf(HosterState.Idle("Voe")), hosterState.value)
    }

    @Test
    fun `hosters fetched while the episode changes are dropped`() = runTest {
        val episodeA = listOf(Hoster(hosterName = "Voe", videoList = emptyList()))
        show(episodeA)

        assertNull(reload(episodeA, onRefetch = { currentEpisodeId = 2L }))
        assertSame(episodeA, hosterList.value)
        assertEquals(listOf(HosterState.Idle("Voe")), hosterState.value)
    }

    @Test
    fun `the new state is shown while the episode stays open`() = runTest {
        val episode = listOf(Hoster(hosterUrl = "https://voe.sx/e/1", hosterName = "Voe"))
        show(episode)

        assertEquals(HosterState.Error("Voe"), reload(episode))
        assertEquals(listOf(HosterState.Error("Voe")), hosterState.value)
    }
}
