package mihon.core.migration.migrations

import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore

class SubtitleAssEnumMigration(
    private val preferenceStore: PreferenceStore,
) : Migration {
    override val version: Float = 131f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        if (migrationContext.dryrun) return true
        val legacy = preferenceStore.getBoolean("pref_override_subtitles_ass", false)
        if (legacy.isSet()) {
            preferenceStore.getInt(
                "pref_override_subtitles_ass_enum",
                0,
            ).set(if (legacy.get()) 1 else 0)
        }
        return true
    }
}
