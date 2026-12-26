package eu.kanade.tachiyomi.ui.browse.manga.source.browse

import androidx.compose.runtime.Composable
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.BrowseMangaSourceScreen as PresentationBrowseMangaSourceScreen

@Composable
fun BrowseMangaSourceScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
    initialQuery: String = "",
) {
    PresentationBrowseMangaSourceScreen(
        appState = appState,
        source = source,
        initialQuery = initialQuery,
    )
}
