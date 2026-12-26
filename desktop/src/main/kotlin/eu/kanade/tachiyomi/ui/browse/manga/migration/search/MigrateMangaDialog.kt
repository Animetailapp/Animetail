package eu.kanade.tachiyomi.ui.browse.manga.migration.search

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MigrateMangaScreen

@Composable
fun MigrateMangaDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
) {
    MigrateMangaScreen(
        appState = appState,
        initialEntry = entry,
    )
}
