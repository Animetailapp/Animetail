package eu.kanade.tachiyomi.extension.manga.installer

import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import eu.kanade.tachiyomi.extension.manga.util.MangaExtensionInstaller
import java.io.File

abstract class InstallerManga {
    abstract suspend fun install(remote: RemoteExtensionWithRepo): LoadedApkExtension
    abstract suspend fun installFile(apkFile: File): LoadedApkExtension
    abstract fun uninstall(ext: LoadedApkExtension)
}

class DesktopInstallerManga(extensionManager: ExtensionManager) : InstallerManga() {

    private val installer = MangaExtensionInstaller(extensionManager)

    override suspend fun install(remote: RemoteExtensionWithRepo): LoadedApkExtension =
        installer.installFromRemote(remote)

    override suspend fun installFile(apkFile: File): LoadedApkExtension =
        installer.installFromFile(apkFile)

    override fun uninstall(ext: LoadedApkExtension) {
        installer.uninstall(ext)
    }
}
