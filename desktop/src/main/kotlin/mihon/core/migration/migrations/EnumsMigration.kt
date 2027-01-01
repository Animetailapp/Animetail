package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class EnumsMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 123f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        preferenceStore.getBoolean("pref_gpu_next", false).set(preferenceStore.getBoolean("gpu_next", false).get())
        return true
    }
}
