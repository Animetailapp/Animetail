package eu.kanade.tachiyomi.extension.manga

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import eu.kanade.tachiyomi.extension.ExtensionUpdateNotifier
import eu.kanade.tachiyomi.extension.manga.installer.DesktopInstallerManga
import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import eu.kanade.tachiyomi.source.Source
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MangaExtensionManager(
    private val extensionManager: ExtensionManager,
    private val updateNotifier: ExtensionUpdateNotifier = ExtensionUpdateNotifier(),
) {

    private val installer = DesktopInstallerManga(extensionManager)

    val installedExtensionsFlow: Flow<List<MangaExtension.Installed>> =
        extensionManager.loadedExtensions.map { list ->
            list.filter { it.mediaType == MediaType.MANGA || it.mangaSources.isNotEmpty() }
                .filter { extensionManager.isExtensionTrusted(it.pkgName) }
                .map { MangaExtension.fromLoaded(it, trusted = true) as MangaExtension.Installed }
        }

    val untrustedExtensionsFlow: Flow<List<MangaExtension.Untrusted>> =
        extensionManager.loadedExtensions.map { list ->
            list.filter { it.mediaType == MediaType.MANGA || it.mangaSources.isNotEmpty() }
                .filterNot { extensionManager.isExtensionTrusted(it.pkgName) }
                .map { MangaExtension.fromLoaded(it, trusted = false) as MangaExtension.Untrusted }
        }

    fun getSourceOrNull(sourceId: Long): Source? = extensionManager.getMangaSource(sourceId)

    fun trust(pkgName: String) {
        extensionManager.trustExtension(pkgName)
    }

    fun untrust(pkgName: String) {
        extensionManager.untrustExtension(pkgName)
    }

    fun revokeAllUnknown(): Int = extensionManager.revokeAllExtensionTrust()

    suspend fun installRemote(remote: RemoteExtensionWithRepo): LoadedApkExtension =
        installer.install(remote)

    fun uninstall(ext: LoadedApkExtension) {
        installer.uninstall(ext)
    }

    fun checkUpdatesSummary(available: List<RemoteExtensionWithRepo>): String {
        val installedByPkg = extensionManager.loadedExtensions.value
            .filter { it.mediaType == MediaType.MANGA || it.mangaSources.isNotEmpty() }
            .associate { it.pkgName to it.versionCode }
        val remoteByPkg = available.associate { it.entry.pkg to it.entry.code }
        val pending = updateNotifier.hasPendingUpdates(installedByPkg, remoteByPkg)
        return updateNotifier.formatUpdateSummary(pending)
    }
}
