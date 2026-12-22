package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.network.NetworkPreferences
import eu.kanade.tachiyomi.network.PREF_DOH_QUAD9
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

/**
 * Mullvad shut down its public DNS over HTTPS service, so anyone who had it selected moves to Quad9.
 */
@Inject
@ContributesIntoSet(AppScope::class)
class RemoveMullvadDohMigration(
    private val networkPreferences: NetworkPreferences,
) : Migration {
    override val version = 147f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val dohProvider = networkPreferences.dohProvider()
        if (dohProvider.get() == REMOVED_MULLVAD_PROVIDER) {
            dohProvider.set(PREF_DOH_QUAD9)
        }

        return true
    }

    private companion object {
        const val REMOVED_MULLVAD_PROVIDER = 9
    }
}
