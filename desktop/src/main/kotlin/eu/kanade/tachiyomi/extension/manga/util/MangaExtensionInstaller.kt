package eu.kanade.tachiyomi.extension.manga.util

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import java.io.File

class MangaExtensionInstaller(private val extensionManager: ExtensionManager) {

    suspend fun installFromFile(apkFile: File): LoadedApkExtension =
        extensionManager.installLocalApk(apkFile, MediaType.MANGA)

    suspend fun installFromRemote(remote: RemoteExtensionWithRepo): LoadedApkExtension =
        extensionManager.installRemoteExtension(remote)

    fun uninstall(ext: LoadedApkExtension) {
        extensionManager.uninstallExtension(ext)
    }
}
