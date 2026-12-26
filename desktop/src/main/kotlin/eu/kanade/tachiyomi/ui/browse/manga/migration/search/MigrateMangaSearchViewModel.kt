package eu.kanade.tachiyomi.ui.browse.manga.migration.search

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager

class MigrateMangaSearchViewModel(private val extensionManager: ExtensionManager) {

    suspend fun searchAcrossSources(
        sources: List<DesktopSourceDescriptor>,
        query: String,
    ): Map<Long, List<MediaEntry>> = buildMap {
        sources.forEach { src ->
            runCatching { extensionManager.search(src, query, 1).entries }
                .onSuccess { put(src.id, it) }
        }
    }
}
