package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class MigrateTriStateMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 99f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        listOf(
            "pref_filter_library_downloaded",
            "pref_filter_library_unread",
            "pref_filter_library_unseen",
            "pref_filter_library_started",
            "pref_filter_library_bookmarked",
            "pref_filter_library_completed",
        ).forEach { key ->
            val b = preferenceStore.getBoolean(key, false)
            if (b.isSet() &&
                b.get()
            ) {
                preferenceStore.getInt(key, 0).set(1)
            }
        }
        return true
    }
}
