package com.animetail.desktop.ui.screens

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.anime.MediaDetailScreen as AndroidParityMediaDetailScreen
import eu.kanade.presentation.entries.manga.MangaScreen as AndroidParityMangaScreen

@Composable
fun MediaDetailScreen(appState: DesktopAppState, initialEntry: MediaEntry) {
    if (initialEntry.mediaType == MediaType.MANGA) {
        AndroidParityMangaScreen(appState = appState, initialEntry = initialEntry)
    } else {
        AndroidParityMediaDetailScreen(appState = appState, initialEntry = initialEntry)
    }
}
