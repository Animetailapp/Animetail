package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.common.preference.getEnum
import tachiyomi.domain.updates.model.UpdatesQuickFilter
import tachiyomi.domain.updates.service.UpdatesPreferences

/**
 * The manga updates screen replaced its three tri-state filters (downloaded, unread, started) with one
 * quick filter. An "is" filter that was left on becomes the matching quick filter; a "not" filter has no
 * equivalent and is dropped. When more than one was on, the most specific one wins.
 */
@Inject
@ContributesIntoSet(AppScope::class)
class UpdatesQuickFilterMigration(
    private val preferenceStore: PreferenceStore,
    private val updatesPreferences: UpdatesPreferences,
) : Migration {
    override val version = 148f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val oldFilters = OLD_FILTERS.map { (key, filter) ->
            preferenceStore.getEnum(key, TriState.DISABLED) to filter
        }

        val migrated = oldFilters
            .firstOrNull { (preference, _) -> preference.get() == TriState.ENABLED_IS }
            ?.second
        if (migrated != null && !updatesPreferences.mangaQuickFilter.isSet()) {
            updatesPreferences.mangaQuickFilter.set(migrated)
        }
        oldFilters.forEach { (preference, _) -> preference.delete() }

        return true
    }

    private companion object {
        val OLD_FILTERS = listOf(
            "pref_filter_updates_started" to UpdatesQuickFilter.STARTED,
            "pref_filter_updates_unread" to UpdatesQuickFilter.UNSEEN,
            "pref_filter_updates_downloaded" to UpdatesQuickFilter.DOWNLOADED,
        )
    }
}
