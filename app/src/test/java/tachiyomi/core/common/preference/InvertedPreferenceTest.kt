package tachiyomi.core.common.preference

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InvertedPreferenceTest {

    private val hideFeedTab = InMemoryPreferenceStore().getBoolean("hide_latest_tab", false)
    private val showFeedTab = hideFeedTab.inverted()

    @Test
    fun `reads the opposite of the stored value`() {
        assertTrue(showFeedTab.get())
        assertTrue(showFeedTab.defaultValue())

        hideFeedTab.set(true)

        assertFalse(showFeedTab.get())
    }

    @Test
    fun `writes the opposite value under the same key`() {
        showFeedTab.set(false)

        assertTrue(hideFeedTab.get())
        assertFalse(showFeedTab.get())
        assertEquals(hideFeedTab.key(), showFeedTab.key())
    }
}
