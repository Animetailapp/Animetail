package eu.kanade.tachiyomi.ui.browse.anime.migration.sources

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.MigrateAnimeSourceScreen

@Composable
fun MigrateAnimeSourceTab(appState: DesktopAppState) {
    MigrateAnimeSourceScreen(appState = appState)
}
