package eu.kanade.tachiyomi.data.watchparty.episode

import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OwnChoiceTest {
    private val first = WatchedContent("Hero Story", episodeNumber = 1.0, episodeName = "", sourceName = "Source")

    @Test
    fun `the next episodes keep the distance of the one that was chosen`() {
        val choice = OwnChoice(animeId = 1, episodeShift = first.shiftTo(13.0))

        assertEquals(14.0, first.copy(episodeNumber = 2.0).numberedAs(choice).episodeNumber)
    }

    @Test
    fun `without a number there is no distance`() {
        val unnumbered = first.copy(episodeNumber = -1.0)

        assertEquals(0.0, first.shiftTo(-1.0))
        assertEquals(0.0, unnumbered.shiftTo(13.0))
        assertEquals(unnumbered, unnumbered.numberedAs(OwnChoice(animeId = 1, episodeShift = 12.0)))
    }

    @Test
    fun `the chosen episode is only for what the room was watching`() {
        val choice = OwnChoice(animeId = 1, episode = ChosenEpisode(first, episodeId = 7))

        assertEquals(7L, choice.episodeIdFor(first))
        assertEquals(null, choice.episodeIdFor(first.copy(episodeNumber = 2.0)))
    }
}
