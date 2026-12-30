package eu.kanade.tachiyomi.ui.updates.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.updates.manga.MangaUpdatesScreen

object MangaUpdatesTab {
    @Composable
    fun title(): String = stringRes("label_recent_updates", "Updates")

    @Composable
    fun Content(
        appState: DesktopAppState,
        onSelectType: ((MediaType) -> Unit)? = null,
    ) {
        MangaUpdatesScreen(
            appState = appState,
            onSelectType = onSelectType,
        )
    }
}
