package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class MigrateRotationViewerValuesMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 60f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        val oldMode = preferenceStore.getInt("pref_default_viewer_key", 0)
        if (oldMode.isSet()) preferenceStore.getInt("pref_default_reading_mode_key", oldMode.get()).set(oldMode.get())
        val oldRot = preferenceStore.getInt("pref_rotation_type_key", 1)
        if (oldRot.isSet()) preferenceStore.getInt("pref_default_orientation_type_key", oldRot.get()).set(oldRot.get())
        return true
    }
}
