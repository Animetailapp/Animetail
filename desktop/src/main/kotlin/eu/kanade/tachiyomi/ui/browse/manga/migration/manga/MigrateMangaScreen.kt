package eu.kanade.tachiyomi.ui.browse.manga.migration.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MigrateMangaScreen as PresentationMigrateMangaScreen

@Composable
fun MigrateMangaScreen(
    appState: DesktopAppState,
    initialEntry: MediaEntry? = null,
) {
    PresentationMigrateMangaScreen(
        appState = appState,
        initialEntry = initialEntry,
    )
}
