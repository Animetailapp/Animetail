package eu.kanade.tachiyomi.ui.player

import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.model.Episode

class PlayerPlaylistTest {

    private val anime = Anime.create().copy(id = 1)
    private val getEpisodes = mockk<GetEpisodesByAnimeId> {
        coEvery { await(1) } returns (10L..13L).map { Episode.create().copy(id = it, animeId = 1) }
    }
    private val playlist = PlayerPlaylist(getEpisodes, mockk(), mockk(), mockk())

    @Test
    fun `a queue of downloads plays in its own order and leaves out other anime`() = runTest {
        val episodes = playlist.episodes(anime, episodeId = 12, queuedIds = listOf(12, 99, 10))

        assertEquals(listOf(12L, 10L), episodes.map { it.id })
    }
}
