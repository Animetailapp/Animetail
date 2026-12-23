package eu.kanade.domain.track.anime.interactor

import eu.kanade.tachiyomi.data.track.model.TrackAnimeMetadata
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.CustomAnimeInfo

class FillCustomAnimeInfoFromTrackerTest {

    private val metadata = TrackAnimeMetadata(
        title = "Sousou no Frieren",
        authors = "Madhouse",
        artists = "",
        description = "After the party of heroes...",
    )

    @Test
    fun `takes the tracker info and leaves what it lacks to the extension`() {
        val info = metadata.fillMissing(1L, current = null)

        assertEquals("Sousou no Frieren", info.title)
        assertEquals("Madhouse", info.author)
        assertNull(info.artist)
        assertNull(info.genre)
    }

    @Test
    fun `keeps the fields the user edited`() {
        val edited = CustomAnimeInfo(id = 1L, title = "Frieren", genre = listOf("Fantasy"), status = 2L)

        val info = metadata.fillMissing(1L, edited)

        assertEquals("Frieren", info.title)
        assertEquals("Madhouse", info.author)
        assertEquals(listOf("Fantasy"), info.genre)
        assertEquals(2L, info.status)
    }
}
