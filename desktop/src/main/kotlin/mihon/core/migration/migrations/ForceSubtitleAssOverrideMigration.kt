package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class ForceSubtitleAssOverrideMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 132f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        preferenceStore.getInt("pref_override_subtitles_ass_enum", 0).set(1)
        return true
    }
}
