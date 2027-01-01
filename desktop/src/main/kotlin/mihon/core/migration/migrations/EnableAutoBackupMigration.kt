package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class EnableAutoBackupMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 84f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        val pref = preferenceStore.getInt("backup_interval", 0)
        if (pref.get() == 0) pref.set(12)
        return true
    }
}
