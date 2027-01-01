package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class ForceMALLogOutMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 54f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        preferenceStore.getString("__track_token_mal", "").delete()
        return true
    }
}
