package eu.kanade.tachiyomi.ui.browse.manga.migration.sources

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState

class MigrateMangaSourceViewModel(private val appState: DesktopAppState) {

    fun countBySource(): Map<Long, Int> =
        appState.sqlDelight.getLibraryEntries(MediaType.MANGA, appState.extrasStore)
            .groupingBy { it.sourceId }
            .eachCount()
}
