package eu.kanade.tachiyomi.ui.browse.anime.migration.sources

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState

class MigrateAnimeSourceViewModel(private val appState: DesktopAppState) {

    fun countBySource(): Map<Long, Int> =
        appState.sqlDelight.getLibraryEntries(MediaType.ANIME, appState.extrasStore)
            .groupingBy { it.sourceId }
            .eachCount()
}
