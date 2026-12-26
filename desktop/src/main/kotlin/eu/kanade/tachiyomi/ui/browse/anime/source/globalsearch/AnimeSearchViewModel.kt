package eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager

class AnimeSearchViewModel(private val extensionManager: ExtensionManager) {

    suspend fun searchSource(source: DesktopSourceDescriptor, query: String, page: Int = 1): List<MediaEntry> =
        extensionManager.search(source, query, page).entries
}
