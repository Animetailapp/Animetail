package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class HorizontalSwipeGestureMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 145f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        if (!preferenceStore.getBoolean(
                "pref_gesture_horizontal_seek",
                true,
            ).isSet()
        ) {
            preferenceStore.getBoolean("pref_gesture_horizontal_seek", true).set(true)
        }
        return true
    }
}
