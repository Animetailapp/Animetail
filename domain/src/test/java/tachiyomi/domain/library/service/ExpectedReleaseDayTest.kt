package tachiyomi.domain.library.service

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ExpectedReleaseDayTest {

    private val zone = ZoneId.of("America/Mexico_City")
    private val lastRelease = LocalDateTime.of(2026, 12, 9, 11, 19).atZone(zone).toInstant().toEpochMilli()

    private fun isDue(today: LocalDate, interval: Int = 7, latestUpload: Long = lastRelease) =
        isExpectedReleaseDay(latestUpload, interval, today, zone)

    @Test
    fun `weekly entry is due on its release weekday and the day after`() {
        isDue(LocalDate.of(2026, 12, 16)) shouldBe true
        isDue(LocalDate.of(2026, 12, 17)) shouldBe true
        isDue(LocalDate.of(2026, 12, 23)) shouldBe true
    }

    @Test
    fun `weekly entry is not due between releases`() {
        isDue(LocalDate.of(2026, 12, 9)) shouldBe false
        isDue(LocalDate.of(2026, 12, 12)) shouldBe false
        isDue(LocalDate.of(2026, 12, 15)) shouldBe false
        isDue(LocalDate.of(2026, 12, 18)) shouldBe false
    }

    @Test
    fun `unknown upload date or custom interval is never due`() {
        isDue(LocalDate.of(2026, 12, 16), latestUpload = 0) shouldBe false
        isDue(LocalDate.of(2026, 12, 16), interval = -7) shouldBe false
        isDue(LocalDate.of(2026, 12, 16), interval = 0) shouldBe false
    }
}
