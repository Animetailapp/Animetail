package mihon.domain.upcoming

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ExpectedReleaseDateTest {

    private val zone = TimeZone.UTC
    private val today = LocalDate(2026, 12, 18)

    @Test
    fun `a weekly entry is expected on its release weekday even when it was found later`() {
        val releasedSaturday = millis(LocalDate(2026, 12, 12))
        val foundMonday = millis(LocalDate(2026, 12, 21))

        assertEquals(
            LocalDate(2026, 12, 19),
            expectedReleaseDate(
                releasedSaturday,
                interval = 7,
                nextUpdate = foundMonday,
                finished = false,
                today,
                zone,
            ),
        )
    }

    @Test
    fun `an entry due today shows today`() {
        assertEquals(
            today,
            expectedReleaseDate(millis(LocalDate(2026, 12, 11)), 7, nextUpdate = 0, finished = false, today, zone),
        )
    }

    @Test
    fun `an entry released today shows today`() {
        assertEquals(today, expectedReleaseDate(millis(today), 7, nextUpdate = 0, finished = false, today, zone))
    }

    @Test
    fun `a stale stored next update no longer hides the entry`() {
        val pastNextUpdate = millis(LocalDate(2026, 12, 10))

        assertEquals(
            LocalDate(2026, 12, 20),
            expectedReleaseDate(millis(LocalDate(2026, 12, 6)), 7, pastNextUpdate, finished = false, today, zone),
        )
    }

    @Test
    fun `custom intervals and entries without upload dates keep the stored next update`() {
        val nextUpdate = millis(LocalDate(2026, 12, 22))

        assertEquals(
            LocalDate(2026, 12, 22),
            expectedReleaseDate(millis(today), -3, nextUpdate, finished = false, today, zone),
        )
        assertEquals(LocalDate(2026, 12, 22), expectedReleaseDate(0, 7, nextUpdate, finished = false, today, zone))
    }

    @Test
    fun `an entry that stopped releasing falls back to the stored next update`() {
        val twoMonthsAgo = millis(LocalDate(2026, 10, 18))

        assertNull(
            expectedReleaseDate(
                twoMonthsAgo,
                7,
                nextUpdate = millis(LocalDate(2026, 12, 1)),
                finished = false,
                today,
                zone,
            ),
        )
    }

    @Test
    fun `a finished entry shows only on the day its last item came out`() {
        val nextUpdate = millis(LocalDate(2026, 12, 25))

        assertEquals(today, expectedReleaseDate(millis(today), 7, nextUpdate, finished = true, today, zone))
        assertNull(
            expectedReleaseDate(millis(LocalDate(2026, 12, 17)), 7, nextUpdate, finished = true, today, zone),
        )
    }

    private fun millis(date: LocalDate) = date.atStartOfDayIn(zone).toEpochMilliseconds()
}
