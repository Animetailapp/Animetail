package mihon.domain.calendar

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FetchTimeLabelTest {

    private val zone = TimeZone.UTC
    private val now = LocalDateTime(2026, 12, 19, 15, 0).toInstant(zone)

    private fun label(year: Int, day: Int, hour: Int, minute: Int, second: Int = 0) = fetchTimeLabel(
        LocalDateTime(year, 12, day, hour, minute, second).toInstant(zone).toEpochMilliseconds(),
        now,
        zone,
    )

    @Test
    fun `under a minute is just now`() {
        assertEquals(FetchTimeLabel.JustNow, label(2026, 19, 14, 59, 30))
    }

    @Test
    fun `a future fetch time is just now`() {
        assertEquals(FetchTimeLabel.JustNow, label(2026, 19, 15, 5))
    }

    @Test
    fun `under an hour counts minutes`() {
        assertEquals(FetchTimeLabel.MinutesAgo(5), label(2026, 19, 14, 55))
        assertEquals(FetchTimeLabel.MinutesAgo(59), label(2026, 19, 14, 1))
    }

    @Test
    fun `earlier today counts whole hours`() {
        assertEquals(FetchTimeLabel.HoursAgo(1), label(2026, 19, 14, 0))
        assertEquals(FetchTimeLabel.HoursAgo(2), label(2026, 19, 12, 30))
    }

    @Test
    fun `less than a day ago but on the previous day shows the time`() {
        assertEquals(FetchTimeLabel.TimeOfDay(LocalTime(23, 30)), label(2026, 18, 23, 30))
    }

    @Test
    fun `older days show the time`() {
        assertEquals(FetchTimeLabel.TimeOfDay(LocalTime(9, 15)), label(2026, 10, 9, 15))
    }
}
