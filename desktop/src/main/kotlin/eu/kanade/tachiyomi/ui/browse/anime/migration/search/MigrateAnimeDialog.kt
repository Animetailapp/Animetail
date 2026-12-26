package eu.kanade.tachiyomi.ui.browse.anime.migration.search

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.MigrateAnimeScreen

@Composable
fun MigrateAnimeDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
) {
    MigrateAnimeScreen(
        appState = appState,
        initialEntry = entry,
    )
}
