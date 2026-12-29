package eu.kanade.tachiyomi.ui.browse.manga.migration.manga

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState

class MigrateMangaViewModel(private val appState: DesktopAppState) {

    fun getLibraryMangasForSource(sourceId: Long): List<MediaEntry> =
        appState.sqlDelight.getLibraryEntries(MediaType.MANGA, appState.extrasStore).filter { it.sourceId == sourceId }
}
