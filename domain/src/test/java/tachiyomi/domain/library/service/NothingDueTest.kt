package tachiyomi.domain.library.service

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class NothingDueTest {

    @Test
    fun `anime library is nothing due when the release period skipped every remaining entry`() {
        isNothingDue(queuedCount = 0, skippedByReleasePeriod = 3) shouldBe true
    }

    @Test
    fun `anime library with every entry completed or not caught up is not reported as nothing due`() {
        isNothingDue(queuedCount = 0, skippedByReleasePeriod = 0) shouldBe false
    }

    @Test
    fun `manga library is nothing due when the release period skipped every remaining entry`() {
        isNothingDue(queuedCount = 0, skippedByReleasePeriod = 1) shouldBe true
    }

    @Test
    fun `manga library with every entry excluded by other restrictions is not reported as nothing due`() {
        isNothingDue(queuedCount = 0, skippedByReleasePeriod = 0) shouldBe false
    }

    @Test
    fun `update with entries to check is never nothing due`() {
        isNothingDue(queuedCount = 2, skippedByReleasePeriod = 5) shouldBe false
    }
}
