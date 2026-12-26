package eu.kanade.tachiyomi.ui.browse.manga.migration.sources

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MigrateMangaSourceScreen

@Composable
fun MigrateMangaSourceTab(appState: DesktopAppState) {
    MigrateMangaSourceScreen(appState = appState)
}
