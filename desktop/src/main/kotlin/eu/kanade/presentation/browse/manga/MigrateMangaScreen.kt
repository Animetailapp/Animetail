package eu.kanade.presentation.browse.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import mihon.feature.migration.list.MigrationScreen

@Composable
fun MigrateMangaScreen(
    appState: DesktopAppState,
    initialEntry: MediaEntry? = null,
) {
    MigrationScreen(
        appState = appState,
        initialEntry = initialEntry,
    )
}
