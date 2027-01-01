package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class VerticalNavigatorMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 25f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        val old = preferenceStore.getBoolean("pref_webtoon_vertical_navigator_on_left", false)
        if (old.isSet()) preferenceStore.getBoolean("pref_webtoon_vertical_navigator", false).set(old.get())
        return true
    }
}
