package mihon.core.migration.migrations

import eu.kanade.tachiyomi.ui.player.HorizontalSwipeGesture
import eu.kanade.tachiyomi.ui.player.settings.GesturePreferences
import kotlinx.coroutines.test.runTest
import mihon.core.migration.MigrationContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.AndroidPreferenceStore

/**
 * The old on/off seek switch carries over to the horizontal swipe choice: on stays Seek, off becomes
 * Off, and an install that never touched the switch keeps the Seek default.
 */
class HorizontalSwipeGestureMigrationTest {

    private val values = mutableMapOf<String, Any?>()
    private val preferenceStore = AndroidPreferenceStore(MapSharedPreferences(values))
    private val gesturePreferences = GesturePreferences(preferenceStore)
    private val migration = HorizontalSwipeGestureMigration(preferenceStore, gesturePreferences)

    private suspend fun migrate() {
        assertTrue(migration(MigrationContext(dryrun = false, previousVersion = 144)))
    }

    @Test
    fun `seek turned off becomes Off`() = runTest {
        values[OLD_KEY] = false
        migrate()
        assertEquals(HorizontalSwipeGesture.Off, gesturePreferences.horizontalSwipeGesture().get())
        assertFalse(OLD_KEY in values)
    }

    @Test
    fun `seek left on stays Seek`() = runTest {
        values[OLD_KEY] = true
        migrate()
        assertEquals(HorizontalSwipeGesture.Seek, gesturePreferences.horizontalSwipeGesture().get())
        assertFalse(OLD_KEY in values)
    }

    @Test
    fun `an untouched switch keeps the default`() = runTest {
        migrate()
        assertEquals(HorizontalSwipeGesture.Seek, gesturePreferences.horizontalSwipeGesture().get())
        assertFalse(gesturePreferences.horizontalSwipeGesture().isSet())
    }

    private companion object {
        const val OLD_KEY = "pref_gesture_horizontal_seek"
    }
}
