package eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager

class MangaSearchViewModel(private val extensionManager: ExtensionManager) {

    suspend fun searchSource(source: DesktopSourceDescriptor, query: String, page: Int = 1): List<MediaEntry> =
        extensionManager.search(source, query, page).entries
}
