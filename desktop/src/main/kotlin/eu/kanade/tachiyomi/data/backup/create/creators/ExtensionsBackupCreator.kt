package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.tachiyomi.data.backup.models.BackupExtension
import java.io.File

class ExtensionsBackupCreator {
    fun invoke(installedApks: List<Pair<String, File>>): List<BackupExtension> {
        return installedApks
            .filter { (_, file) -> file.exists() && file.isFile }
            .mapNotNull { (pkgName, file) ->
                runCatching {
                    BackupExtension(
                        pkgName = pkgName,
                        apk = file.readBytes(),
                    )
                }.getOrNull()
            }
            .sortedBy { it.pkgName }
    }
}
