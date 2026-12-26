package eu.kanade.tachiyomi.extension.anime.util

import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import java.io.File

class AnimeExtensionInstallActivity(extensionManager: ExtensionManager) {

    private val service = AnimeExtensionInstallService(extensionManager)

    suspend fun handleInstallRequest(apkFile: File): Result<LoadedApkExtension> =
        service.installApk(apkFile)
}
