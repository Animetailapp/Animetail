package mihon.core.migration.migrations

import android.content.SharedPreferences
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

/** An in-memory [SharedPreferences] for the boolean and string values these preferences keep. */
private class MapSharedPreferences(private val values: MutableMap<String, Any?>) : SharedPreferences {
    override fun getAll(): Map<String, *> = values.toMap()
    override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
    override fun getStringSet(key: String, defValues: Set<String>?) = defValues
    override fun getInt(key: String, defValue: Int) = defValue
    override fun getLong(key: String, defValue: Long) = defValue
    override fun getFloat(key: String, defValue: Float) = defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
    override fun contains(key: String) = key in values
    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {}
    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {}

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val changes = mutableMapOf<String, Any?>()

        override fun putString(key: String, value: String?) = apply { changes[key] = value }
        override fun putStringSet(key: String, values: Set<String>?) = this
        override fun putInt(key: String, value: Int) = this
        override fun putLong(key: String, value: Long) = this
        override fun putFloat(key: String, value: Float) = this
        override fun putBoolean(key: String, value: Boolean) = apply { changes[key] = value }
        override fun remove(key: String) = apply { changes[key] = null }
        override fun clear() = this
        override fun commit(): Boolean {
            changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
            return true
        }
        override fun apply() {
            commit()
        }
    }
}
