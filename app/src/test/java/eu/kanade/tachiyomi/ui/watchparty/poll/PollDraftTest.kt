package eu.kanade.tachiyomi.ui.watchparty.poll

import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.PollOption
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PollDraftTest {
    private val frieren = PlannedAnime("Frieren", "One", sourceId = 1)
    private val season = PlannedAnime("Season 2", "One", sourceId = 1, seriesTitle = "Frieren")

    @Test
    fun `an anime takes the first empty option, named as its source does`() {
        val draft = PollDraft()
        draft.write(0, "Something else")
        draft.addAnime(frieren)
        draft.addAnime(season)
        assertEquals(
            listOf(
                PollOption("Something else"),
                PollOption("Frieren", frieren),
                PollOption(season.fullTitle(), season),
            ),
            draft.toPoll().options,
        )
    }

    @Test
    fun `an option written again is no longer that anime`() {
        val draft = PollDraft()
        draft.addAnime(frieren)
        draft.write(0, "Bleach")
        assertEquals(PollOption("Bleach"), draft.options.first())
    }
}
