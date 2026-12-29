package eu.kanade.tachiyomi.ui.browse.anime.migration.anime

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState

class MigrateAnimeViewModel(private val appState: DesktopAppState) {

    fun getLibraryAnimesForSource(sourceId: Long): List<MediaEntry> =
        appState.sqlDelight.getLibraryEntries(MediaType.ANIME, appState.extrasStore).filter { it.sourceId == sourceId }
}
