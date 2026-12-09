package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PartialSubtitlesTest {

    @Test
    fun `complete subtitles come before signs and songs, otherwise in order`() {
        val tracks = listOf(
            VideoTrack(1, "English (Signs/Songs (Retail) (OCR))", "en"),
            VideoTrack(2, "English (Signs/Songs (Retail) (OCR))_1", "en"),
            VideoTrack(3, "English (Dialogue (Retail) (OCR))", "en"),
            VideoTrack(4, "Español (Forzados)", "es"),
            VideoTrack(5, "English (Dubtitle(AI))", "en"),
        )

        assertEquals(listOf(3, 5, 1, 2, 4), PartialSubtitles.completeFirst(tracks).map { it.id })
    }

    @Test
    fun `a remembered language falls on the complete track`() {
        val tracks = listOf(
            VideoTrack(1, "English (Signs/Songs)", "en"),
            VideoTrack(2, "English (Dialogue)", "en"),
        )

        val picked = RememberedTrack("English", "en").findIn(PartialSubtitles.completeFirst(tracks))

        assertEquals(2, picked?.id)
    }
}
