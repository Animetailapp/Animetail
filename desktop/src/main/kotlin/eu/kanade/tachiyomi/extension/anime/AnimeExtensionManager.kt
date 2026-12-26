package eu.kanade.tachiyomi.extension.anime

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.extension.ExtensionUpdateNotifier
import eu.kanade.tachiyomi.extension.anime.installer.DesktopInstallerAnime
import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AnimeExtensionManager(
    private val extensionManager: ExtensionManager,
    private val updateNotifier: ExtensionUpdateNotifier = ExtensionUpdateNotifier(),
) {

    private val installer = DesktopInstallerAnime(extensionManager)

    val installedExtensionsFlow: Flow<List<AnimeExtension.Installed>> =
        extensionManager.loadedExtensions.map { list ->
            list.filter { it.mediaType == MediaType.ANIME || it.animeSources.isNotEmpty() }
                .filter { extensionManager.isExtensionTrusted(it.pkgName) }
                .map { AnimeExtension.fromLoaded(it, trusted = true) as AnimeExtension.Installed }
        }

    val untrustedExtensionsFlow: Flow<List<AnimeExtension.Untrusted>> =
        extensionManager.loadedExtensions.map { list ->
            list.filter { it.mediaType == MediaType.ANIME || it.animeSources.isNotEmpty() }
                .filterNot { extensionManager.isExtensionTrusted(it.pkgName) }
                .map { AnimeExtension.fromLoaded(it, trusted = false) as AnimeExtension.Untrusted }
        }

    fun getSourceOrNull(sourceId: Long): AnimeSource? = extensionManager.getAnimeSource(sourceId)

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
            .filter { it.mediaType == MediaType.ANIME || it.animeSources.isNotEmpty() }
            .associate { it.pkgName to it.versionCode }
        val remoteByPkg = available.associate { it.entry.pkg to it.entry.code }
        val pending = updateNotifier.hasPendingUpdates(installedByPkg, remoteByPkg)
        return updateNotifier.formatUpdateSummary(pending)
    }
}
