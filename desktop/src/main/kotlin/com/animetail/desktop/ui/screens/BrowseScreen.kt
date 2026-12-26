package com.animetail.desktop.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.BrowseScreen as AndroidParityBrowseScreen
import com.animetail.desktop.data.MediaType
import eu.kanade.presentation.browse.anime.SourceCatalogScreen as AndroidParitySourceCatalogScreen
import eu.kanade.presentation.browse.manga.BrowseMangaSourceScreen as AndroidParityMangaSourceCatalogScreen
import eu.kanade.presentation.browse.anime.SourceFeedScreen as AndroidParitySourceFeedScreen

val SOURCE_BADGE_COLORS = listOf(
    Color(0xFF1565C0),
    Color(0xFF2E7D32),
    Color(0xFF6A1B9A),
    Color(0xFFC62828),
    Color(0xFF00695C),
    Color(0xFFEF6C00),
    Color(0xFF283593),
    Color(0xFF4E342E),
)

@Composable
fun BrowseScreen(
    appState: DesktopAppState,
    initialQuery: String = "",
    initialTab: Int = 0,
) {
    AndroidParityBrowseScreen(appState = appState, initialQuery = initialQuery, initialTab = initialTab)
}

@Composable
fun SourceCatalogScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
    initialQuery: String = "",
) {
    if (source.mediaType == MediaType.MANGA) {
        AndroidParityMangaSourceCatalogScreen(appState = appState, source = source, initialQuery = initialQuery)
    } else {
        AndroidParitySourceCatalogScreen(appState = appState, source = source, initialQuery = initialQuery)
    }
}

@Composable
fun SourceFeedScreen(
    appState: DesktopAppState,
    source: DesktopSourceDescriptor,
) {
    AndroidParitySourceFeedScreen(appState = appState, source = source)
}
