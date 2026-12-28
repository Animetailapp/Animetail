package eu.kanade.tachiyomi.data.connections.discord.log

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.ZoneOffset
import java.time.ZonedDateTime

class WeeklySummaryTest {

    @Test
    fun `waits until Sunday evening`() {
        assertEquals(Duration.ofDays(4), timeUntilNextSummary(at(day = 23, hour = 20)))
        assertEquals(Duration.ofHours(1), timeUntilNextSummary(at(day = 27, hour = 19)))
    }

    @Test
    fun `waits a whole week once this Sunday's has passed`() {
        assertEquals(Duration.ofDays(7), timeUntilNextSummary(at(day = 27, hour = 20)))
    }

    @Test
    fun `a long list is cut and says how many are missing`() {
        val text = summaryText(List(30) { "Entry $it" }) { "and $it more" }

        assertEquals(26, text.lines().size)
        assertEquals("and 5 more", text.lines().last())
    }

    private fun at(day: Int, hour: Int) = ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, ZoneOffset.UTC)
}
