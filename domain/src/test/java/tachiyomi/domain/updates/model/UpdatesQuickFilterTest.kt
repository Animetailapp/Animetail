package tachiyomi.domain.updates.model

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class UpdatesQuickFilterTest {

    @Test
    fun `all keeps every update`() {
        UpdatesQuickFilter.ALL.matches(seen = true, started = false, downloaded = false) shouldBe true
        UpdatesQuickFilter.ALL.matches(seen = false, started = true, downloaded = true) shouldBe true
    }

    @Test
    fun `unseen keeps only updates that are not seen`() {
        UpdatesQuickFilter.UNSEEN.matches(seen = false, started = false, downloaded = false) shouldBe true
        UpdatesQuickFilter.UNSEEN.matches(seen = true, started = false, downloaded = true) shouldBe false
    }

    @Test
    fun `started keeps unseen updates with progress`() {
        UpdatesQuickFilter.STARTED.matches(seen = false, started = true, downloaded = false) shouldBe true
        UpdatesQuickFilter.STARTED.matches(seen = false, started = false, downloaded = false) shouldBe false
    }

    @Test
    fun `started drops finished updates that kept their progress`() {
        UpdatesQuickFilter.STARTED.matches(seen = true, started = true, downloaded = false) shouldBe false
    }

    @Test
    fun `downloaded ignores seen state`() {
        UpdatesQuickFilter.DOWNLOADED.matches(seen = true, started = false, downloaded = true) shouldBe true
        UpdatesQuickFilter.DOWNLOADED.matches(seen = false, started = true, downloaded = false) shouldBe false
    }
}
