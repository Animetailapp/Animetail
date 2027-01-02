package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.data.track.komga.Komga
import eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdates
import eu.kanade.tachiyomi.data.track.simkl.Simkl
import eu.kanade.tachiyomi.source.MangaSource
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CanTrackTest {

    private val animeSource = mockk<AnimeSource>()
    private val mangaSource = mockk<MangaSource>()

    @Test
    fun `an anime service doesn't track manga`() {
        val simkl = mockk<Simkl>()

        assertTrue(simkl.canTrack(animeSource))
        assertFalse(simkl.canTrack(mangaSource))
    }

    @Test
    fun `a manga service doesn't track anime`() {
        val mangaUpdates = mockk<MangaUpdates>()

        assertTrue(mangaUpdates.canTrack(mangaSource))
        assertFalse(mangaUpdates.canTrack(animeSource))
    }

    @Test
    fun `a server's own service only tracks what comes from it`() {
        val komga = mockk<Komga>()
        every { komga.accept(mangaSource) } returns false

        assertFalse(komga.canTrack(mangaSource))
    }
}
