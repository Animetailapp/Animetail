package eu.kanade.tachiyomi.ui.browse.manga.migration.search

import androidx.compose.runtime.Composable
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.BrowseMangaSourceScreen

@Composable
fun MangaSourceSearchScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
    initialQuery: String = "",
) {
    BrowseMangaSourceScreen(
        appState = appState,
        source = source,
        initialQuery = initialQuery,
    )
}
