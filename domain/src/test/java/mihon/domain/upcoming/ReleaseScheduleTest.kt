package mihon.domain.upcoming

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReleaseScheduleTest {

    private val zone = TimeZone.UTC
    private val today = LocalDate(2026, 12, 18)
    private val until = LocalDate(2027, 1, 15)

    @Test
    fun `a weekly entry repeats on its release weekday`() {
        val mondays = uploads(LocalDate(2026, 12, 14), LocalDate(2026, 12, 7), LocalDate(2026, 11, 30))

        assertEquals(
            listOf(LocalDate(2026, 12, 21), LocalDate(2026, 12, 28), LocalDate(2027, 1, 4), LocalDate(2027, 1, 11)),
            schedule(mondays),
        )
    }

    @Test
    fun `a skipped week doesn't double the interval`() {
        val mondays =
            uploads(LocalDate(2026, 12, 14), LocalDate(2026, 12, 7), LocalDate(2026, 11, 16), LocalDate(2026, 11, 9))

        assertEquals(LocalDate(2026, 12, 21), schedule(mondays).first())
    }

    @Test
    fun `late uploads and batches keep the weekly rhythm`() {
        val mostlyMondays = uploads(
            LocalDate(2026, 12, 14),
            LocalDate(2026, 12, 13),
            LocalDate(2026, 12, 1),
            LocalDate(2026, 11, 26),
            LocalDate(2026, 11, 16),
            LocalDate(2026, 11, 9),
            LocalDate(2026, 11, 2),
        )

        assertEquals(LocalDate(2026, 12, 21), schedule(mostlyMondays).first())
    }

    @Test
    fun `an entry released today starts today`() {
        val fridays = uploads(today, LocalDate(2026, 12, 11))

        assertEquals(
            listOf(today, LocalDate(2026, 12, 25), LocalDate(2027, 1, 1), LocalDate(2027, 1, 8), until),
            schedule(fridays),
        )
    }

    @Test
    fun `the stored next update is used without enough upload dates or once the entry stopped releasing`() {
        val nextUpdate = millis(LocalDate(2026, 12, 22))

        assertEquals(listOf(LocalDate(2026, 12, 22)), schedule(uploads(LocalDate(2026, 12, 15)), nextUpdate))
        assertEquals(
            listOf(LocalDate(2026, 12, 22)),
            schedule(uploads(LocalDate(2026, 10, 19), LocalDate(2026, 10, 12)), nextUpdate),
        )
        assertEquals(emptyList<LocalDate>(), schedule(emptyList(), millis(LocalDate(2026, 12, 10))))
    }

    @Test
    fun `a finished entry shows only on the day its last item came out`() {
        assertEquals(listOf(today), schedule(uploads(today, LocalDate(2026, 12, 11)), finished = true))
        assertEquals(emptyList<LocalDate>(), schedule(uploads(LocalDate(2026, 12, 17)), finished = true))
    }

    private fun schedule(uploads: List<Long>, nextUpdate: Long = 0, finished: Boolean = false) =
        releaseSchedule(uploads, nextUpdate, finished, today, until, zone)

    private fun uploads(vararg days: LocalDate) = days.map(::millis)

    private fun millis(date: LocalDate) = date.atStartOfDayIn(zone).toEpochMilliseconds()
}
