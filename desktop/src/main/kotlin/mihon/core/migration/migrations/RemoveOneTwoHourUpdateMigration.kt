package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class RemoveOneTwoHourUpdateMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 61f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        val interval = preferenceStore.getInt("pref_library_update_interval_key", 0)
        if (interval.get() in
            1..2
        ) {
            interval.set(0)
        }
        return true
    }
}
