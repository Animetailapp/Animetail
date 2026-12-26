package eu.kanade.presentation.browse.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import mihon.feature.migration.list.MigrationScreen

@Composable
fun MigrateAnimeScreen(
    appState: DesktopAppState,
    initialEntry: MediaEntry? = null,
) {
    MigrationScreen(
        appState = appState,
        initialEntry = initialEntry,
    )
}
