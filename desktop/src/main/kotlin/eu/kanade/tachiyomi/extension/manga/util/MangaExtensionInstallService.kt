package eu.kanade.tachiyomi.extension.manga.util

import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MangaExtensionInstallService(extensionManager: ExtensionManager) {

    private val installer = MangaExtensionInstaller(extensionManager)

    suspend fun installApk(apkFile: File): Result<LoadedApkExtension> = withContext(Dispatchers.IO) {
        runCatching { installer.installFromFile(apkFile) }
    }

    suspend fun installRemote(remote: RemoteExtensionWithRepo): Result<LoadedApkExtension> =
        withContext(Dispatchers.IO) {
            runCatching { installer.installFromRemote(remote) }
        }
}
