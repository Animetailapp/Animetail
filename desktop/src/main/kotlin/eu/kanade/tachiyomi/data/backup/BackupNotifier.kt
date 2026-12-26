package eu.kanade.tachiyomi.data.backup

import java.io.File

data class BackupNotificationEvent(
    val title: String,
    val message: String,
    val progress: Int = 0,
    val max: Int = 0,
    val isError: Boolean = false,
    val file: File? = null,
)

class BackupNotifier(
    private val onNotify: (BackupNotificationEvent) -> Unit = {},
) {
    fun showBackupProgress(progress: Int = 0, max: Int = 0) {
        onNotify(
            BackupNotificationEvent(
                title = "Creating backup",
                message = if (max > 0) "$progress / $max" else "In progress",
                progress = progress,
                max = max,
            ),
        )
    }

    fun showBackupComplete(file: File?) {
        onNotify(
            BackupNotificationEvent(
                title = "Backup created",
                message = file?.name.orEmpty(),
                file = file,
            ),
        )
    }

    fun showBackupError(reason: String?) {
        onNotify(
            BackupNotificationEvent(
                title = "Backup failed",
                message = reason.orEmpty(),
                isError = true,
            ),
        )
    }

    fun showRestoreProgress(current: String, progress: Int, max: Int) {
        onNotify(
            BackupNotificationEvent(
                title = "Restoring backup",
                message = "$current ($progress/$max)",
                progress = progress,
                max = max,
            ),
        )
    }

    fun showRestoreComplete(errorCount: Int, errorLogFile: File?) {
        onNotify(
            BackupNotificationEvent(
                title = "Restore complete",
                message = if (errorCount > 0) "$errorCount errors" else "Success",
                isError = errorCount > 0,
                file = errorLogFile,
            ),
        )
    }

    fun showRestoreError(reason: String?) {
        onNotify(
            BackupNotificationEvent(
                title = "Restore failed",
                message = reason.orEmpty(),
                isError = true,
            ),
        )
    }
}
