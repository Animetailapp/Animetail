package eu.kanade.domain.extension.manga.interactor

import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetMangaExtensionLanguages(
    private val extensionManager: MangaExtensionManager,
) {
    fun subscribe(): Flow<List<String>> =
        extensionManager.installedExtensionsFlow.map { extensions ->
            extensions
                .mapNotNull { it.lang?.takeIf { l -> l.isNotBlank() } }
                .distinct()
                .sortedWith(LocaleHelper.comparator)
        }
}
