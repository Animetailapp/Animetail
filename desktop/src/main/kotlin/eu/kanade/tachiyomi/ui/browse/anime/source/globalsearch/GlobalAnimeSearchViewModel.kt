package eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager

class GlobalAnimeSearchViewModel(private val extensionManager: ExtensionManager) {

    private val searchHelper = AnimeSearchViewModel(extensionManager)

    suspend fun searchAll(sources: List<DesktopSourceDescriptor>, query: String): Map<Long, List<MediaEntry>> =
        buildMap {
            sources.forEach { src ->
                runCatching { searchHelper.searchSource(src, query) }
                    .onSuccess { put(src.id, it) }
            }
        }
}
