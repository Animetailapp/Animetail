package mihon.domain.upcoming

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import mihon.domain.upcoming.model.Release
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReleaseNumberTest {

    private val lastRelease = LocalDate(2026, 12, 22)
    private val nextWeek = LocalDate(2026, 12, 29)
    private val releases = listOf(release(10.0, LocalDate(2026, 12, 15)), release(11.0, lastRelease))

    @Test
    fun `a day whose item is already out keeps that item's number`() {
        assertEquals(11, numberOn(lastRelease, releases))
    }

    @Test
    fun `a later day follows the newest released item`() {
        assertEquals(12, numberOn(nextWeek, releases))
    }

    @Test
    fun `the source's numbering wins over the tracker's`() {
        assertEquals(12, numberOn(nextWeek, releases, trackerNext = 1))
        assertEquals(12, numberOn(nextWeek, releases, trackerNext = 24))
    }

    @Test
    fun `unnumbered items take the tracker's number`() {
        val unnumbered = listOf(release(-1.0, lastRelease))
        assertEquals(7, numberOn(nextWeek, unnumbered, trackerNext = 7))
        assertEquals(6, numberOn(lastRelease, unnumbered, trackerNext = 7))
    }

    @Test
    fun `without any numbering there is no number`() {
        assertNull(numberOn(nextWeek, listOf(release(-1.0, lastRelease))))
        assertNull(numberOn(nextWeek, emptyList()))
    }

    private fun numberOn(day: LocalDate, releases: List<Release>, trackerNext: Int = 0) =
        releaseNumberOn(day, releases, trackerNext, TimeZone.UTC)

    private fun release(number: Double, day: LocalDate) =
        Release(number, uploadedAt = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
}
