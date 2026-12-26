package eu.kanade.tachiyomi.extension.anime.installer

import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import eu.kanade.tachiyomi.extension.anime.util.AnimeExtensionInstaller
import java.io.File

abstract class InstallerAnime {
    abstract suspend fun install(remote: RemoteExtensionWithRepo): LoadedApkExtension
    abstract suspend fun installFile(apkFile: File): LoadedApkExtension
    abstract fun uninstall(ext: LoadedApkExtension)
}

class DesktopInstallerAnime(extensionManager: ExtensionManager) : InstallerAnime() {

    private val installer = AnimeExtensionInstaller(extensionManager)

    override suspend fun install(remote: RemoteExtensionWithRepo): LoadedApkExtension =
        installer.installFromRemote(remote)

    override suspend fun installFile(apkFile: File): LoadedApkExtension =
        installer.installFromFile(apkFile)

    override fun uninstall(ext: LoadedApkExtension) {
        installer.uninstall(ext)
    }
}
