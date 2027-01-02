package mihon.feature.upcoming

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import mihon.feature.upcoming.anime.airingTimeOn
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime

class AiringTimeTest {

    private val zone = TimeZone.of("Europe/Madrid")
    private val airingDay = LocalDate(2026, 12, 20)

    private fun animeAiring(episode: Int, day: LocalDate, time: LocalTime): Anime {
        val airingAt = day.atTime(time).toInstant(zone).epochSeconds
        return Anime.create().copy(viewerFlags = (episode.toLong() shl 8) or (airingAt shl 24))
    }

    @Test
    fun `returns the local time when the airing falls on the release date`() {
        val anime = animeAiring(episode = 13, day = airingDay, time = LocalTime(11, 20))

        assertEquals(LocalTime(11, 20), anime.airingTimeOn(airingDay, zone))
    }

    @Test
    fun `returns null when the airing is on another day`() {
        val anime = animeAiring(episode = 13, day = airingDay, time = LocalTime(11, 20))

        assertNull(anime.airingTimeOn(LocalDate(2026, 12, 27), zone))
    }

    @Test
    fun `returns null when the airing is unknown`() {
        assertNull(Anime.create().airingTimeOn(airingDay, zone))
    }
}
