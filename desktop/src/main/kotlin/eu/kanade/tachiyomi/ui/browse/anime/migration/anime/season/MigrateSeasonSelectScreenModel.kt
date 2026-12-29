package eu.kanade.tachiyomi.ui.browse.anime.migration.anime.season

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState

class MigrateSeasonSelectScreenModel(
    private val appState: DesktopAppState,
    val parentEntry: MediaEntry,
) {
    fun getSeasons(): List<MediaEntry> = appState.sqlDelight.getSeasons(parentEntry.id, appState.extrasStore)
}
