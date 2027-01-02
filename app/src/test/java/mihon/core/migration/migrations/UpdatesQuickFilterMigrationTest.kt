package mihon.core.migration.migrations

import kotlinx.coroutines.test.runTest
import mihon.core.migration.MigrationContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.AndroidPreferenceStore
import tachiyomi.domain.updates.model.UpdatesQuickFilter
import tachiyomi.domain.updates.service.UpdatesPreferences

class UpdatesQuickFilterMigrationTest {

    private val values = mutableMapOf<String, Any?>()
    private val preferenceStore = AndroidPreferenceStore(MapSharedPreferences(values))
    private val updatesPreferences = UpdatesPreferences(preferenceStore)
    private val migration = UpdatesQuickFilterMigration(preferenceStore, updatesPreferences)

    private suspend fun migrate() {
        assertTrue(migration(MigrationContext(dryrun = false, previousVersion = 146)))
    }

    @Test
    fun `an enabled unread filter becomes the unseen quick filter`() = runTest {
        values[UNREAD_KEY] = "ENABLED_IS"
        migrate()
        assertEquals(UpdatesQuickFilter.UNSEEN, updatesPreferences.mangaQuickFilter.get())
        assertFalse(UNREAD_KEY in values)
    }

    @Test
    fun `the most specific filter wins when several were on`() = runTest {
        values[UNREAD_KEY] = "ENABLED_IS"
        values[STARTED_KEY] = "ENABLED_IS"
        values[DOWNLOADED_KEY] = "ENABLED_IS"
        migrate()
        assertEquals(UpdatesQuickFilter.STARTED, updatesPreferences.mangaQuickFilter.get())
    }

    @Test
    fun `a not filter has no equivalent and is dropped`() = runTest {
        values[DOWNLOADED_KEY] = "ENABLED_NOT"
        migrate()
        assertFalse(updatesPreferences.mangaQuickFilter.isSet())
        assertFalse(DOWNLOADED_KEY in values)
    }

    @Test
    fun `an already chosen quick filter is kept`() = runTest {
        updatesPreferences.mangaQuickFilter.set(UpdatesQuickFilter.DOWNLOADED)
        values[UNREAD_KEY] = "ENABLED_IS"
        migrate()
        assertEquals(UpdatesQuickFilter.DOWNLOADED, updatesPreferences.mangaQuickFilter.get())
    }

    private companion object {
        const val UNREAD_KEY = "pref_filter_updates_unread"
        const val STARTED_KEY = "pref_filter_updates_started"
        const val DOWNLOADED_KEY = "pref_filter_updates_downloaded"
    }
}
