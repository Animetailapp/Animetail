package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.episode.isSameAs
import eu.kanade.tachiyomi.data.watchparty.episode.isSameTitle
import eu.kanade.tachiyomi.data.watchparty.episode.likenessTo
import eu.kanade.tachiyomi.data.watchparty.episode.matching
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.items.episode.model.Episode

class PartyEpisodeTest {
    private val content = WatchedContent("Re:Zero - Season 2", 3.0, "Episode 3", "One")

    private fun episode(id: Long, number: Double, name: String) =
        Episode.create().copy(id = id, episodeNumber = number, name = name)

    @Test
    fun `titles are compared without punctuation`() {
        assertTrue(content.isSameAs(content.copy(title = "ReZero Season 2", sourceName = "Other")))
        assertFalse(content.isSameAs(content.copy(episodeNumber = 4.0)))
        assertFalse("!!!".isSameTitle("???"))
    }

    @Test
    fun `seasons with the same name belong to their series`() {
        val season = content.copy(title = "Season 2", seriesTitle = "Re:Zero")
        assertTrue(season.isSameAs(season.copy(durationMillis = 1)))
        assertFalse(season.isSameAs(season.copy(seriesTitle = "Overlord")))
    }

    @Test
    fun `episodes without a number are found by their name`() {
        val movie = content.copy(episodeNumber = -1.0, episodeName = "The movie")
        val episodes = listOf(episode(1, -1.0, "Trailer"), episode(2, -1.0, "The Movie"))
        assertEquals(2, episodes.matching(movie)?.id)
    }

    @Test
    fun `the version with the same name goes before others with the same number`() {
        val episodes = listOf(episode(1, 3.0, "Episode 3 (Dub)"), episode(2, 3.0, "Episode 3"), episode(3, 4.0, "4"))
        assertEquals(2, episodes.matching(content)?.id)
        assertNull(episodes.matching(content.copy(episodeNumber = 9.0)))
    }

    @Test
    fun `titles that share most of their words are alike`() {
        assertEquals(1f, "Sousou no Frieren".likenessTo("Sousou no Frieren!"))
        assertTrue("Frieren: Beyond Journey's End".likenessTo("Frieren Beyond Journeys End (Dub)") > .5f)
        assertTrue("One Piece".likenessTo("Frieren") == 0f)
        assertTrue("葬送のフリーレン".likenessTo("葬送のフリーレン") == 1f)
    }
}
