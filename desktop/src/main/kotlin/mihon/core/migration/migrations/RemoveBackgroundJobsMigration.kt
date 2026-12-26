package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class RemoveBackgroundJobsMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 97f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        return true
    }
}
