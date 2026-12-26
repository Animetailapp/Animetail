package mihon.feature.upcoming

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import mihon.feature.upcoming.anime.nextAiring
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime

class NextAiringTest {

    private val zone = TimeZone.of("Europe/Madrid")
    private val day = LocalDate(2026, 12, 20)
    private val now = day.atTime(LocalTime(10, 0)).toInstant(zone)

    private fun animeAiring(id: Long, episode: Int, time: LocalTime, date: LocalDate = day): Anime {
        val airingAt = date.atTime(time).toInstant(zone).epochSeconds
        return Anime.create().copy(id = id, viewerFlags = (episode.toLong() shl 8) or (airingAt shl 24))
    }

    @Test
    fun `picks the closest airing after now`() {
        val later = animeAiring(1, 5, LocalTime(20, 0))
        val sooner = animeAiring(2, 11, LocalTime(11, 20))

        val next = nextAiring(listOf(later, sooner), now, zone)

        assertEquals(2L, next?.anime?.id)
        assertEquals(11, next?.episode)
        assertEquals(LocalTime(11, 20), next?.time)
        assertEquals(day, next?.date)
    }

    @Test
    fun `ignores airings that already happened`() {
        val past = animeAiring(1, 5, LocalTime(8, 30))
        val tomorrow = animeAiring(2, 3, LocalTime(8, 30), LocalDate(2026, 12, 21))

        assertEquals(2L, nextAiring(listOf(past, tomorrow), now, zone)?.anime?.id)
    }

    @Test
    fun `returns null when no airing time is known ahead`() {
        val past = animeAiring(1, 5, LocalTime(8, 30))

        assertNull(nextAiring(listOf(past, Anime.create()), now, zone))
    }
}
