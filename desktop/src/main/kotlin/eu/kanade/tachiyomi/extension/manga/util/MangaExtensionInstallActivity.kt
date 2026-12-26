package eu.kanade.tachiyomi.extension.manga.util

import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import java.io.File

class MangaExtensionInstallActivity(extensionManager: ExtensionManager) {

    private val service = MangaExtensionInstallService(extensionManager)

    suspend fun handleInstallRequest(apkFile: File): Result<LoadedApkExtension> =
        service.installApk(apkFile)
}
