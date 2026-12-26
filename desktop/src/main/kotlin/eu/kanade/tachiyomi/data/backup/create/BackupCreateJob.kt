package eu.kanade.tachiyomi.data.backup.create

import eu.kanade.tachiyomi.data.backup.BackupNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class BackupCreateJob(
    private val notifier: BackupNotifier = BackupNotifier(),
) {
    suspend fun run(
        outputDir: File,
        createAction: suspend (File) -> File,
    ): Result<File> = withContext(Dispatchers.IO) {
        notifier.showBackupProgress()
        val target = File(outputDir, BackupCreator.defaultFilename())
        runCatching {
            val created = createAction(target)
            notifier.showBackupComplete(created)
            created
        }.onFailure { err ->
            notifier.showBackupError(err.message)
        }
    }
}
