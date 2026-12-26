package eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager

class GlobalMangaSearchViewModel(private val extensionManager: ExtensionManager) {

    private val searchHelper = MangaSearchViewModel(extensionManager)

    suspend fun searchAll(sources: List<DesktopSourceDescriptor>, query: String): Map<Long, List<MediaEntry>> =
        buildMap {
            sources.forEach { src ->
                runCatching { searchHelper.searchSource(src, query) }
                    .onSuccess { put(src.id, it) }
            }
        }
}
