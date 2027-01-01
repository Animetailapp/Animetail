package eu.kanade.domain.extension.anime.interactor

import eu.kanade.domain.extension.anime.model.AnimeExtensions
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetAnimeExtensionsByType(
    private val extensionManager: AnimeExtensionManager,
) {
    fun subscribe(
        searchQuery: String = "",
        available: List<AnimeExtension.Available> = emptyList(),
    ): Flow<AnimeExtensions> {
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
            AnimeExtensions(
                updates = filteredUpdates,
                installed = filteredInstalled,
                available = filteredAvailable,
                untrusted = filteredUntrusted,
            )
        }
    }
}
