package eu.kanade.tachiyomi.extension.anime.util

import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AnimeExtensionInstallService(extensionManager: ExtensionManager) {

    private val installer = AnimeExtensionInstaller(extensionManager)

    suspend fun installApk(apkFile: File): Result<LoadedApkExtension> = withContext(Dispatchers.IO) {
        runCatching { installer.installFromFile(apkFile) }
    }

    suspend fun installRemote(remote: RemoteExtensionWithRepo): Result<LoadedApkExtension> =
        withContext(Dispatchers.IO) {
            runCatching { installer.installFromRemote(remote) }
        }
}
