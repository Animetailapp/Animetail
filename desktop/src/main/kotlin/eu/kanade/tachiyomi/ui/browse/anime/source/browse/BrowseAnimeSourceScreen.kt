package eu.kanade.tachiyomi.ui.browse.anime.source.browse

import androidx.compose.runtime.Composable
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.SourceCatalogScreen

@Composable
fun BrowseAnimeSourceScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
    initialQuery: String = "",
) {
    SourceCatalogScreen(
        appState = appState,
        source = source,
        initialQuery = initialQuery,
    )
}
