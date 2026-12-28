package tachiyomi.domain.updates.service

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.updates.model.ReleaseScreen

class UpdatesPreferencesTest {

    private val preferences = UpdatesPreferences(InMemoryPreferenceStore())

    @Test
    fun `each screen has its own design`() {
        layoutKey(ReleaseScreen.UPDATES, upcomingFollowsUpdates = false) shouldBe "pref_updates_layout"
        layoutKey(ReleaseScreen.UPCOMING, upcomingFollowsUpdates = false) shouldBe "pref_upcoming_layout"
    }

    @Test
    fun `upcoming uses the design of the updates when it follows them`() {
        layoutKey(ReleaseScreen.UPDATES, upcomingFollowsUpdates = true) shouldBe "pref_updates_layout"
        layoutKey(ReleaseScreen.UPCOMING, upcomingFollowsUpdates = true) shouldBe "pref_updates_layout"
    }

    private fun layoutKey(screen: ReleaseScreen, upcomingFollowsUpdates: Boolean) =
        preferences.releaseList(screen, upcomingFollowsUpdates).layout.key()
}
