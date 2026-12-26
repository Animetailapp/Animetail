package mihon.core.migration.migrations

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import mihon.core.migration.Migration
import mihon.core.migration.MigrationContext
import java.io.File

@Inject
@ContributesIntoSet(AppScope::class)
class DeleteExternalChapterCacheDirMigration(
    private val context: Context,
) : Migration {
    override val version = 26f

    override suspend fun invoke(migrationContext: MigrationContext): Boolean {
        val chapterCache = File(context.getCacheDir(), "chapter_disk_cache")
        if (chapterCache.exists()) {
            chapterCache.deleteRecursively()
        }
        return true
    }
}
