package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class InstallationIdMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = Migration.ALWAYS

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        val id = preferenceStore.getString("installation_id", "")
        if (id.get().isBlank()) id.set(java.util.UUID.randomUUID().toString())
        return true
    }
}
