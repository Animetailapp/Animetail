package eu.kanade.tachiyomi.ui.browse.anime.extension.details

import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension

class AnimeExtensionDetailsViewModel(
    private val extensionManager: ExtensionManager,
    val extension: LoadedApkExtension,
) {
    fun isTrusted(): Boolean = extensionManager.isExtensionTrusted(extension.pkgName)

    fun setTrusted(trusted: Boolean) {
        if (trusted) {
            extensionManager.trustExtension(extension.pkgName)
        } else {
            extensionManager.untrustExtension(extension.pkgName)
        }
    }

    fun uninstall() {
        extensionManager.uninstallExtension(extension)
    }
}
