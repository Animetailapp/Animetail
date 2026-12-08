package mihon.core.migration.migrations

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.track.TrackerManager
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext

/**
 * Simkl Auth v1 client IDs cannot be migrated to Auth v2, so existing v1 logins must re-authenticate.
 */
@Inject
@ContributesIntoSet(AppScope::class)
class LogOutSimklAuthV1Migration(
    private val trackerManager: TrackerManager,
) : Migration {
    override val version = 146f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val simkl = trackerManager.simkl
        if (simkl.isLoggedIn && simkl.restoreToken()?.isLegacyV1() != false) {
            simkl.logout()
        }

        return true
    }
}
