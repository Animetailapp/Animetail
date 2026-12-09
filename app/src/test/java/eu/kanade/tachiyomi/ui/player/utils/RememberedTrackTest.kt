package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RememberedTrackTest {

    @Test
    fun `finds the track with the same name`() {
        val tracks = listOf(track(1, "English"), track(2, "Spanish"))

        assertEquals(2, remembered("Spanish").findIn(tracks)?.id)
    }

    @Test
    fun `ignores the track numbering that changes between videos`() {
        val tracks = listOf(track(1, "Spanish (Track 12 (SPA))"), track(2, "Spanish Signs (Track 13 (SPA))"))

        assertEquals(1, remembered("Spanish (Track 37 (SPA))").findIn(tracks)?.id)
    }

    @Test
    fun `falls back to the closest track in the same language when the name changed`() {
        val tracks = listOf(
            track(1, "English"),
            track(2, "Español (Latinoamérica)", "spa"),
            track(3, "Español (España)", "spa"),
        )

        assertEquals(3, remembered("Spanish (España)", "es").findIn(tracks)?.id)
    }

    @Test
    fun `no match when the language isn't offered`() {
        val tracks = listOf(track(1, "English"), track(2, "Portuguese"))

        assertNull(remembered("Spanish", "es").findIn(tracks))
    }

    @Test
    fun `a track without a known language only matches by name`() {
        val tracks = listOf(track(1, "Signs"), track(2, "Full Subs"))

        assertNull(remembered("Songs & Signs", null).findIn(tracks))
    }

    @Test
    fun `a name shared by tracks in other languages matches only the remembered language`() {
        val tracks = listOf(track(1, "Full", "eng"), track(2, "Full", "spa"))

        assertEquals(2, remembered("Full", "es").findIn(tracks)?.id)
    }

    @Test
    fun `an untitled track doesn't match by its empty name`() {
        val tracks = listOf(track(1, "", "eng"), track(2, "Spanish", "spa"))

        assertEquals(2, remembered("", "es").findIn(tracks)?.id)
    }

    @Test
    fun `turned off matches nothing`() {
        assertNull(RememberedTrack.OFF.findIn(listOf(track(1, "English"))))
    }

    @Test
    fun `remembers the language from the name when the track has no tag`() {
        assertEquals("es", RememberedTrack.of(track(4, "Spanish (Track 37 (SPA))")).language)
    }

    private fun track(id: Int, name: String, language: String? = null) = VideoTrack(id, name, language)

    private fun remembered(name: String, language: String? = LanguageTags.normalize(name)) =
        RememberedTrack(name = name, language = language)
}
