package eu.kanade.tachiyomi.ui.updates.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.updates.anime.UpdatesScreen

object AnimeUpdatesTab {
    @Composable
    fun title(): String = stringRes("label_recent_updates", "Updates")

    @Composable
    fun Content(
        appState: DesktopAppState,
        onSelectType: ((MediaType) -> Unit)? = null,
    ) {
        UpdatesScreen(
            appState = appState,
            initialType = MediaType.ANIME,
            onSelectType = onSelectType,
        )
    }
}
