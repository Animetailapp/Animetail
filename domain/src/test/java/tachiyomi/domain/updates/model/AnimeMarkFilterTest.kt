package tachiyomi.domain.updates.model

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.TriState

class AnimeMarkFilterTest {

    @Test
    fun `disabled filters accept everything`() {
        assertTrue(matchesMarkFilters(true, true, TriState.DISABLED, TriState.DISABLED))
        assertTrue(matchesMarkFilters(false, false, TriState.DISABLED, TriState.DISABLED))
    }

    @Test
    fun `include keeps only marked updates`() {
        assertTrue(matchesMarkFilters(true, false, TriState.ENABLED_IS, TriState.DISABLED))
        assertFalse(matchesMarkFilters(false, false, TriState.ENABLED_IS, TriState.DISABLED))
    }

    @Test
    fun `exclude keeps only unmarked updates`() {
        assertTrue(matchesMarkFilters(false, false, TriState.DISABLED, TriState.ENABLED_NOT))
        assertFalse(matchesMarkFilters(false, true, TriState.DISABLED, TriState.ENABLED_NOT))
    }

    @Test
    fun `both filters must pass`() {
        assertFalse(matchesMarkFilters(true, false, TriState.ENABLED_IS, TriState.ENABLED_IS))
        assertTrue(matchesMarkFilters(true, true, TriState.ENABLED_IS, TriState.ENABLED_IS))
    }
}
