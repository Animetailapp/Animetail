package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class VideoPlayerPreferenceMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 126f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        val sub = preferenceStore.getString("pref_sub_select_conf", "")
        if (sub.get().isBlank()) sub.delete()
        return true
    }
}
