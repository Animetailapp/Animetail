package eu.kanade.domain.extension.manga.interactor

import eu.kanade.domain.extension.manga.model.MangaExtensions
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetMangaExtensionsByType(
    private val extensionManager: MangaExtensionManager,
) {
    fun subscribe(
        searchQuery: String = "",
        available: List<MangaExtension.Available> = emptyList(),
    ): Flow<MangaExtensions> {
        val q = searchQuery.trim()
        return combine(
            extensionManager.installedExtensionsFlow,
            extensionManager.untrustedExtensionsFlow,
        ) { installed, untrusted ->
            val installedPkgs = installed.map { it.pkgName }.toSet()
            val filteredInstalled = installed.filter {
                q.isEmpty() || it.name.contains(q, true) ||
                    it.pkgName.contains(q, true)
            }
            val filteredUpdates = filteredInstalled.filter { it.hasUpdate }
            val filteredAvailable = available.filter {
                it.pkgName !in installedPkgs &&
                    (q.isEmpty() || it.name.contains(q, true) || it.pkgName.contains(q, true))
            }
            val filteredUntrusted = untrusted.filter {
                q.isEmpty() || it.name.contains(q, true) ||
                    it.pkgName.contains(q, true)
            }
            MangaExtensions(
                updates = filteredUpdates,
                installed = filteredInstalled,
                available = filteredAvailable,
                untrusted = filteredUntrusted,
            )
        }
    }
}
