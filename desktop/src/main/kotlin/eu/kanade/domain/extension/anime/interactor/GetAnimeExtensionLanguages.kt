package eu.kanade.domain.extension.anime.interactor

import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetAnimeExtensionLanguages(
    private val extensionManager: AnimeExtensionManager,
) {
    fun subscribe(): Flow<List<String>> =
        extensionManager.installedExtensionsFlow.map { extensions ->
            extensions
                .mapNotNull { it.lang?.takeIf { l -> l.isNotBlank() } }
                .distinct()
                .sortedWith(LocaleHelper.comparator)
        }
}
