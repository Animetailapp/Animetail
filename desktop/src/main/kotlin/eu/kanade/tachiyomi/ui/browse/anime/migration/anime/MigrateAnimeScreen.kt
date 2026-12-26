package eu.kanade.tachiyomi.ui.browse.anime.migration.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.MigrateAnimeScreen as PresentationMigrateAnimeScreen

@Composable
fun MigrateAnimeScreen(
    appState: DesktopAppState,
    initialEntry: MediaEntry? = null,
) {
    PresentationMigrateAnimeScreen(
        appState = appState,
        initialEntry = initialEntry,
    )
}
