package eu.kanade.tachiyomi.data.backup.restore

import eu.kanade.tachiyomi.data.backup.BackupNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class BackupRestoreJob(
    private val notifier: BackupNotifier = BackupNotifier(),
) {
    suspend fun run(
        backupFile: File,
        restoreAction: suspend (File) -> RestoreSummary,
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            restoreAction(backupFile)
        }.onFailure { err ->
            notifier.showRestoreError(err.message)
        }
    }
}
