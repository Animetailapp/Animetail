package eu.kanade.tachiyomi.data.backup.restore.restorers

import eu.kanade.tachiyomi.data.backup.models.BackupExtension
import java.io.File

class ExtensionsRestorer {
    fun restore(
        backupExtensions: List<BackupExtension>,
        outputDir: File,
        onInstall: suspend (pkgName: String, apkFile: File) -> Unit,
    ): List<Pair<String, File>> {
        if (!outputDir.exists()) outputDir.mkdirs()
        return backupExtensions.mapNotNull { ext ->
            if (ext.pkgName.isBlank() || ext.apk.isEmpty()) return@mapNotNull null
            val target = File(outputDir, "${ext.pkgName}.apk")
            runCatching {
                target.writeBytes(ext.apk)
                ext.pkgName to target
            }.getOrNull()
        }
    }

    suspend fun restoreAndInstall(
        backupExtensions: List<BackupExtension>,
        outputDir: File,
        onInstall: suspend (pkgName: String, apkFile: File) -> Unit,
    ): Int {
        val written = restore(backupExtensions, outputDir, onInstall)
        written.forEach { (pkg, file) -> onInstall(pkg, file) }
        return written.size
    }
}
