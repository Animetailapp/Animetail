package eu.kanade.tachiyomi.ui.updates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.ui.updates.anime.AnimeUpdatesTab
import eu.kanade.tachiyomi.ui.updates.manga.MangaUpdatesTab

object UpdatesTab {
    @Composable
    fun title(): String = stringRes("label_recent_updates", "Updates")

    @Composable
    fun Content(appState: DesktopAppState) {
        var activeType by remember { mutableStateOf(MediaType.ANIME) }
        if (activeType == MediaType.ANIME) {
            AnimeUpdatesTab.Content(appState = appState, onSelectType = { activeType = it })
        } else {
            MangaUpdatesTab.Content(appState = appState, onSelectType = { activeType = it })
        }
    }
}
